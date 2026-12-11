"""Export the project document as DOCX and standalone HTML using only Python stdlib."""
from __future__ import annotations

import base64
from datetime import datetime, timezone
from html import escape
from pathlib import Path
import re
import sqlite3
import struct
import xml.etree.ElementTree as ET
from zipfile import ZipFile, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'KAHU_Documento_del_Sistema.md'
W = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main'
R = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships'
NS = f'xmlns:w="{W}" xmlns:r="{R}"'
media: list[tuple[str, bytes]] = []
relationships: list[str] = []
image_id = 0


def inline(text: str, *, header: bool = False) -> str:
    result = []
    for part in re.split(r'(\*\*[^*]+\*\*|`[^`]+`)', text):
        if not part:
            continue
        props = []
        if part.startswith('**'):
            part = part[2:-2]
            props.append('<w:b/>')
        elif part.startswith('`'):
            part = part[1:-1]
            props.append('<w:rFonts w:ascii="Consolas" w:hAnsi="Consolas"/><w:sz w:val="18"/>')
        if header:
            props.append('<w:color w:val="FFFFFF"/><w:b/>')
        result.append(f'<w:r><w:rPr>{"".join(props)}</w:rPr><w:t xml:space="preserve">{escape(part)}</w:t></w:r>')
    return ''.join(result)


def paragraph(text: str, style: str = 'Normal', *, keep: bool = False) -> str:
    props = f'<w:pStyle w:val="{style}"/>'
    if keep:
        props += '<w:keepNext/>'
    return f'<w:p><w:pPr>{props}</w:pPr>{inline(text)}</w:p>'


def table(rows: list[list[str]]) -> str:
    columns = len(rows[0])
    proportions = {2: [2800, 7100], 3: [1000, 2700, 6200], 4: [850, 2100, 3700, 3250]}
    widths = proportions.get(columns, [9900 // columns] * columns)
    grid = ''.join(f'<w:gridCol w:w="{width}"/>' for width in widths)
    content = []
    for index, row in enumerate(rows):
        cells = []
        for column, value in enumerate(row):
            color = 'D16D34' if index == 0 else ('F8F1E8' if index % 2 else 'FFFFFF')
            cells.append(
                f'<w:tc><w:tcPr><w:tcW w:w="{widths[column]}" w:type="dxa"/>'
                f'<w:shd w:fill="{color}"/></w:tcPr>'
                '<w:p><w:pPr><w:pStyle w:val="TableText"/></w:pPr>'
                f'{inline(value, header=index == 0)}</w:p></w:tc>'
            )
        properties = '<w:cantSplit/>' + ('<w:tblHeader/>' if index == 0 else '')
        content.append(f'<w:tr><w:trPr>{properties}</w:trPr>{"".join(cells)}</w:tr>')
    borders = ''.join(f'<w:{side} w:val="single" w:sz="4" w:color="DFD1C1"/>'
                      for side in ['top', 'left', 'bottom', 'right', 'insideH', 'insideV'])
    return (
        '<w:tbl><w:tblPr><w:tblW w:w="9900" w:type="dxa"/>'
        '<w:tblLayout w:type="fixed"/>'
        f'<w:tblBorders>{borders}</w:tblBorders>'
        '<w:tblCellMar><w:top w:w="80" w:type="dxa"/><w:left w:w="100" w:type="dxa"/>'
        '<w:bottom w:w="80" w:type="dxa"/><w:right w:w="100" w:type="dxa"/></w:tblCellMar>'
        f'</w:tblPr><w:tblGrid>{grid}</w:tblGrid>{"".join(content)}</w:tbl>'
        '<w:p><w:pPr><w:spacing w:after="80"/></w:pPr></w:p>'
    )


def picture(path: Path, caption: str) -> str:
    global image_id
    image_id += 1
    data = path.read_bytes()
    assert data[:8] == b'\x89PNG\r\n\x1a\n', path
    width, height = struct.unpack('>II', data[16:24])
    cx = 6_287_000
    cy = round(cx * height / width)
    filename = f'image{image_id}.png'
    media.append((filename, data))
    relationships.append(
        f'<Relationship Id="rIdImage{image_id}" Type="{R}/image" Target="media/{filename}"/>'
    )
    drawing = f'''<w:p><w:pPr><w:jc w:val="center"/><w:keepNext/></w:pPr><w:r><w:drawing>
<wp:inline xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" distT="0" distB="0" distL="0" distR="0">
<wp:extent cx="{cx}" cy="{cy}"/><wp:docPr id="{image_id}" name="{filename}" descr="{escape(caption, quote=True)}"/>
<a:graphic xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
<pic:pic xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:nvPicPr><pic:cNvPr id="{image_id}" name="{filename}"/><pic:cNvPicPr/></pic:nvPicPr>
<pic:blipFill><a:blip r:embed="rIdImage{image_id}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="{cx}" cy="{cy}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>
</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>'''
    return drawing + paragraph(caption, 'Caption')


def html_inline(text: str) -> str:
    text = escape(text)
    text = re.sub(r'\*\*([^*]+)\*\*', r'<strong>\1</strong>', text)
    return re.sub(r'`([^`]+)`', r'<code>\1</code>', text)


def build_body(source: str) -> tuple[str, str]:
    lines = source.splitlines()
    word, html = [], []
    index = 0
    while index < len(lines):
        line = lines[index].strip()
        if not line:
            index += 1
            continue
        if line == '<!-- pagebreak -->':
            word.append('<w:p><w:r><w:br w:type="page"/></w:r></w:p>')
            html.append('<div class="pagebreak"></div>')
        elif line.startswith('```'):
            language = line[3:]
            code = []
            index += 1
            while index < len(lines) and not lines[index].startswith('```'):
                code.append(lines[index])
                index += 1
            if language == 'json':
                import json
                json.loads('\n'.join(code))
            if language == 'sql':
                with sqlite3.connect(':memory:') as connection:
                    connection.executescript('\n'.join(code))
                    assert len(connection.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall()) == 3
            word.extend(paragraph(code_line or ' ', 'Code') for code_line in code)
            html.append(f'<pre><code>{escape(chr(10).join(code))}</code></pre>')
        elif line.startswith('|'):
            rows = []
            while index < len(lines) and lines[index].lstrip().startswith('|'):
                cells = [cell.strip() for cell in lines[index].strip().strip('|').split('|')]
                if not all(re.fullmatch(r':?-+:?', cell) for cell in cells):
                    rows.append(cells)
                index += 1
            assert all(len(row) == len(rows[0]) for row in rows)
            word.append(table(rows))
            html.append('<table>' + ''.join('<tr>' + ''.join(
                f'<{"th" if r == 0 else "td"}>{html_inline(cell)}</{"th" if r == 0 else "td"}>' for cell in row
            ) + '</tr>' for r, row in enumerate(rows)) + '</table>')
            continue
        elif line.startswith('!['):
            match = re.fullmatch(r'!\[(.*?)\]\((.*?)\)', line)
            assert match, line
            caption, relative_path = match.groups()
            path = ROOT / relative_path
            word.append(picture(path, caption))
            encoded = base64.b64encode(path.read_bytes()).decode('ascii')
            html.append(f'<figure><img alt="{escape(caption, quote=True)}" src="data:image/png;base64,{encoded}"><figcaption>{escape(caption)}</figcaption></figure>')
        elif line.startswith('#'):
            level = len(line) - len(line.lstrip('#'))
            text = line[level:].strip()
            style = 'Title' if level == 1 else ('Subtitle' if text.startswith('Documento de ') else f'Heading{level - 1}')
            word.append(paragraph(text, style))
            html.append(f'<h{min(level, 6)}>{html_inline(text)}</h{min(level, 6)}>')
        else:
            text = line
            while index + 1 < len(lines) and lines[index + 1].strip() and not re.match(r'[#|!<`]', lines[index + 1]):
                index += 1
                text += ' ' + lines[index].strip()
            next_content = next((value.strip() for value in lines[index + 1:] if value.strip()), '')
            word.append(paragraph(text, keep=next_content.startswith('![')))
            html.append(f'<p>{html_inline(text)}</p>')
        index += 1
    return ''.join(word), '\n'.join(html)


def main() -> None:
    source = SOURCE.read_text(encoding='utf-8')
    word_body, html_body = build_body(source)
    section = ('<w:sectPr><w:footerReference w:type="default" r:id="rIdFooter"/>'
               '<w:pgSz w:w="11906" w:h="16838"/>'
               '<w:pgMar w:top="1000" w:right="1000" w:bottom="1000" w:left="1000" w:header="400" w:footer="440"/>'
               '</w:sectPr>')
    document = f'<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document {NS}><w:body>{word_body}{section}</w:body></w:document>'
    styles = f'''<w:styles {NS}>
<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:sz w:val="22"/><w:color w:val="352B25"/><w:lang w:val="es-MX"/></w:rPr></w:rPrDefault>
<w:pPrDefault><w:pPr><w:spacing w:after="120" w:line="264" w:lineRule="auto"/><w:widowControl/></w:pPr></w:pPrDefault></w:docDefaults>
<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>
<w:style w:type="paragraph" w:styleId="Title"><w:name w:val="Title"/><w:pPr><w:spacing w:before="1600" w:after="260"/></w:pPr><w:rPr><w:b/><w:sz w:val="76"/><w:color w:val="D16D34"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Subtitle"><w:name w:val="Subtitle"/><w:pPr><w:spacing w:after="420"/></w:pPr><w:rPr><w:sz w:val="32"/><w:color w:val="613B26"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/><w:pPr><w:keepNext/><w:spacing w:before="300" w:after="160"/><w:outlineLvl w:val="0"/></w:pPr><w:rPr><w:b/><w:sz w:val="31"/><w:color w:val="D16D34"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/><w:pPr><w:keepNext/><w:spacing w:before="230" w:after="100"/><w:outlineLvl w:val="1"/></w:pPr><w:rPr><w:b/><w:sz w:val="25"/><w:color w:val="613B26"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="TableText"><w:name w:val="Table Text"/><w:basedOn w:val="Normal"/><w:pPr><w:spacing w:after="35" w:line="240" w:lineRule="auto"/></w:pPr><w:rPr><w:sz w:val="19"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Code"><w:name w:val="Code"/><w:pPr><w:spacing w:after="0" w:line="220" w:lineRule="auto"/><w:ind w:left="140"/><w:shd w:fill="F6F0E8"/></w:pPr><w:rPr><w:rFonts w:ascii="Consolas" w:hAnsi="Consolas"/><w:sz w:val="16"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Caption"><w:name w:val="Caption"/><w:basedOn w:val="Normal"/><w:pPr><w:jc w:val="center"/><w:spacing w:after="180"/></w:pPr><w:rPr><w:i/><w:sz w:val="18"/><w:color w:val="613B26"/></w:rPr></w:style>
</w:styles>'''
    footer = f'<w:ftr {NS}><w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:rPr><w:sz w:val="18"/><w:color w:val="613B26"/></w:rPr><w:t>KAHÚ · Documento del sistema · </w:t></w:r><w:fldSimple w:instr="PAGE"><w:r><w:t>1</w:t></w:r></w:fldSimple></w:p></w:ftr>'
    overrides = ''.join(f'<Override PartName="/{name}" ContentType="{content_type}"/>' for name, content_type in [
        ('word/document.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml'),
        ('word/styles.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml'),
        ('word/settings.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml'),
        ('word/footer1.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml'),
        ('docProps/core.xml', 'application/vnd.openxmlformats-package.core-properties+xml'),
    ])
    content_types = f'<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Default Extension="png" ContentType="image/png"/>{overrides}</Types>'
    root_rels = f'<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rIdDoc" Type="{R}/officeDocument" Target="word/document.xml"/><Relationship Id="rIdCore" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/></Relationships>'
    doc_rels = '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' + ''.join(relationships) + f'<Relationship Id="rIdStyles" Type="{R}/styles" Target="styles.xml"/><Relationship Id="rIdSettings" Type="{R}/settings" Target="settings.xml"/><Relationship Id="rIdFooter" Type="{R}/footer" Target="footer1.xml"/></Relationships>'
    now = datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace('+00:00', 'Z')
    core = f'<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"><dc:title>KAHÚ: documento del sistema</dc:title><dc:creator>Proyecto KAHÚ</dc:creator><dc:language>es-MX</dc:language><dcterms:created xsi:type="dcterms:W3CDTF">{now}</dcterms:created></cp:coreProperties>'
    parts = {'[Content_Types].xml': content_types, '_rels/.rels': root_rels, 'word/document.xml': document,
             'word/styles.xml': styles, 'word/settings.xml': f'<w:settings {NS}><w:updateFields w:val="true"/></w:settings>',
             'word/footer1.xml': footer, 'word/_rels/document.xml.rels': doc_rels, 'docProps/core.xml': core}
    docx_path = ROOT / 'KAHU_Documento_del_Sistema.docx'
    with ZipFile(docx_path, 'w', ZIP_DEFLATED) as package:
        for name, value in parts.items():
            ET.fromstring(value)
            package.writestr(name, '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' + value if not value.startswith('<?xml') else value)
        for name, data in media:
            package.writestr('word/media/' + name, data)
    with ZipFile(docx_path) as package:
        assert package.testzip() is None
        assert len([name for name in package.namelist() if name.startswith('word/media/')]) == 6
        for name in package.namelist():
            if name.endswith('.xml') or name.endswith('.rels'):
                ET.fromstring(package.read(name))

    css = '''body{font:16px/1.55 'Segoe UI',Arial,sans-serif;color:#352b25;background:#eee7df;margin:0}main{max-width:990px;margin:30px auto;padding:55px;background:#fff;box-shadow:0 5px 25px #0001}h1{font-size:56px;color:#D16D34;margin-top:40px}h2{font-size:27px;color:#D16D34;margin-top:38px}h3{font-size:21px;color:#613B26}table{width:100%;border-collapse:collapse;font-size:14px;margin:18px 0}th{background:#D16D34;color:#fff;text-align:left}td,th{border:1px solid #dfd1c1;padding:9px;vertical-align:top}tr:nth-child(even){background:#f8f1e8}pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#f6f0e8;padding:16px;font-size:12px}code{font-family:Consolas,monospace}figure{margin:22px 0;text-align:center;break-inside:avoid}figure img{max-width:100%;max-height:870px;width:auto}figcaption{color:#613B26;font-size:14px;font-style:italic}.pagebreak{border-top:1px solid #e7d3bb;margin:35px 0}@media print{@page{size:A4;margin:17mm}body{background:white;font-size:10pt}main{padding:0;margin:0;max-width:none;box-shadow:none}h1{font-size:34pt}h2{font-size:17pt}h3{font-size:13pt}table{font-size:8pt}thead{display:table-header-group}tr{break-inside:avoid}figure img{max-height:215mm}.pagebreak{break-before:page;border:0;margin:0}h2,h3{break-after:avoid}pre{font-size:8pt}}'''
    html_path = ROOT / 'KAHU_Documento_del_Sistema.html'
    html_path.write_text(f'<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>KAHÚ · Documento del sistema</title><style>{css}</style></head><body><main>{html_body}</main></body></html>', encoding='utf-8')
    print(f'DOCX válido: {docx_path.name} ({docx_path.stat().st_size:,} bytes), {len(media)} ilustraciones integradas.')
    print(f'HTML autónomo: {html_path.name}; ejemplos JSON y esquema SQL comprobados en memoria.')


if __name__ == '__main__':
    main()
