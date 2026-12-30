// Nhập & Xuất từ vựng đa định dạng (TXT, CSV, Excel .xls/.xlsx, Word .doc/.docx, JSON)
window.BQ_FileIO = (() => {
  const HEADERS = [
    'Từ vựng',
    'Từ loại',
    'Phiên âm',
    'Nghĩa tiếng Việt',
    'Ví dụ tiếng Anh',
    'Dịch ví dụ',
    'Chủ đề',
    'Trình độ'
  ];

  function escHtml(s) {
    return String(s || '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function downloadBlob(content, filename, mimeType) {
    const blob = content instanceof Blob ? content : new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    setTimeout(() => {
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
    }, 500);
  }

  function wordRow(w) {
    const pos = window.BQ_PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning);
    return [w.word, pos, w.pronunciation, w.meaning, w.example, w.translation, w.topic, w.level];
  }

  function exportTxt(words) {
    const lines = [HEADERS.join(' | ')];
    words.forEach(w => lines.push(wordRow(w).map(v => String(v || '').replace(/[\r\n|]+/g, ' ')).join(' | ')));
    downloadBlob('\uFEFF' + lines.join('\n'), `BQ_VocaPlay_TuVung_${Date.now()}.txt`, 'text/plain;charset=utf-8');
  }

  function exportCsv(words) {
    const csvEsc = v => `"${String(v || '').replace(/"/g, '""')}"`;
    const lines = [HEADERS.map(csvEsc).join(',')];
    words.forEach(w => lines.push(wordRow(w).map(csvEsc).join(',')));
    downloadBlob('\uFEFF' + lines.join('\n'), `BQ_VocaPlay_TuVung_${Date.now()}.csv`, 'text/csv;charset=utf-8');
  }

  function exportExcelXml(words) {
    const rowsXml = [HEADERS, ...words.map(wordRow)]
      .map((row, rIdx) => {
        const cells = row
          .map(cell => `<Cell${rIdx === 0 ? ' ss:StyleID="hdr"' : ''}><Data ss:Type="String">${escHtml(cell)}</Data></Cell>`)
          .join('');
        return `<Row>${cells}</Row>`;
      })
      .join('');
    const xml = `<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
  <Styles><Style ss:ID="hdr"><Font ss:Bold="1"/><Interior ss:Color="#D9E8FB" ss:Pattern="Solid"/></Style></Styles>
  <Worksheet ss:Name="TuVung">
    <Table>${rowsXml}</Table>
  </Worksheet>
</Workbook>`;
    downloadBlob('\uFEFF' + xml, `BQ_VocaPlay_TuVung_${Date.now()}.xls`, 'application/vnd.ms-excel;charset=utf-8');
  }

  function exportWordDoc(words) {
    const trs = words
      .map(w => `<tr>${wordRow(w).map(c => `<td style="border:1px solid #cbd5e1;padding:6px 8px;">${escHtml(c)}</td>`).join('')}</tr>`)
      .join('');
    const html = `<html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:w="urn:schemas-microsoft-com:office:word" xmlns="http://www.w3.org/TR/REC-html40">
<head><meta charset="utf-8"><title>BQ VocaPlay Từ Vựng</title></head>
<body style="font-family:Segoe UI,Arial,sans-serif;">
<h2 style="color:#1565C0;">BQ VocaPlay — Bảng Từ Vựng (${words.length} từ)</h2>
<table style="border-collapse:collapse;width:100%;font-size:12pt;">
<thead><tr>${HEADERS.map(h => `<th style="border:1px solid #94a3b8;background:#e2e8f0;padding:8px;text-align:left;">${escHtml(h)}</th>`).join('')}</tr></thead>
<tbody>${trs}</tbody>
</table></body></html>`;
    downloadBlob('\uFEFF' + html, `BQ_VocaPlay_TuVung_${Date.now()}.doc`, 'application/msword;charset=utf-8');
  }

  function exportJson(words) {
    downloadBlob(JSON.stringify(words, null, 2), `BQ_VocaPlay_Backup_${Date.now()}.json`, 'application/json;charset=utf-8');
  }

  function parseCsvLine(line, delimiter) {
    const res = [];
    let cur = '';
    let inQuotes = false;
    for (let i = 0; i < line.length; i++) {
      const ch = line[i];
      if (inQuotes) {
        if (ch === '"' && line[i + 1] === '"') {
          cur += '"';
          i++;
        } else if (ch === '"') {
          inQuotes = false;
        } else {
          cur += ch;
        }
      } else {
        if (ch === '"') inQuotes = true;
        else if (ch === delimiter) {
          res.push(cur.trim());
          cur = '';
        } else {
          cur += ch;
        }
      }
    }
    res.push(cur.trim());
    return res;
  }

  function rowsToWords(rows) {
    const out = [];
    for (const cols of rows) {
      if (!cols || cols.length < 2) continue;
      const first = (cols[0] || '').trim();
      if (!first) continue;
      const lower = first.toLowerCase();
      if (['word', 'từ vựng', 'tu vung', 'english', 'stt'].includes(lower)) continue;

      // Hỗ trợ cả dạng 8 cột (có Từ loại ở cột 2) và dạng 2-7 cột
      let word = first;
      let partOfSpeech = '';
      let pronunciation = '';
      let meaning = '';
      let example = '';
      let translation = '';
      let topic = 'Imported';
      let level = 'Intermediate';

      if (cols.length >= 4 && /^\([a-z]+\)|danh từ|động từ|tính từ|trạng từ/i.test(cols[1] || '')) {
        partOfSpeech = cols[1] || '';
        pronunciation = cols[2] || '';
        meaning = cols[3] || '';
        example = cols[4] || '';
        translation = cols[5] || '';
        topic = cols[6] || 'Imported';
        level = cols[7] || 'Intermediate';
      } else if (cols.length === 2) {
        meaning = cols[1] || '';
      } else if (cols.length === 3) {
        if (cols[1].startsWith('/')) {
          pronunciation = cols[1];
          meaning = cols[2];
        } else {
          meaning = cols[1];
          topic = cols[2] || 'Imported';
        }
      } else {
        pronunciation = cols[1] || '';
        meaning = cols[2] || '';
        example = cols[3] || '';
        translation = cols[4] || '';
        topic = cols[5] || 'Imported';
        level = cols[6] || 'Intermediate';
      }

      if (!word || !meaning) continue;
      out.push({ word, partOfSpeech, pronunciation, meaning, example, translation, topic, level });
    }
    return out;
  }

  // Giải nén ZIP chuẩn (hỗ trợ nhập file .xlsx / .docx trực tiếp bằng Web DecompressionStream)
  async function unzipEntries(arrayBuffer) {
    const bytes = new Uint8Array(arrayBuffer);
    const view = new DataView(arrayBuffer);
    const entries = {};
    let i = 0;
    while (i + 30 < bytes.length) {
      if (view.getUint32(i, true) !== 0x04034b50) {
        i++;
        continue;
      }
      const method = view.getUint16(i + 8, true);
      const compSize = view.getUint32(i + 18, true);
      const nameLen = view.getUint16(i + 26, true);
      const extraLen = view.getUint16(i + 28, true);
      const name = new TextDecoder().decode(bytes.slice(i + 30, i + 30 + nameLen));
      const dataStart = i + 30 + nameLen + extraLen;
      const slice = bytes.slice(dataStart, dataStart + compSize);
      if (method === 0) {
        entries[name] = new TextDecoder().decode(slice);
      } else if (method === 8 && typeof DecompressionStream !== 'undefined') {
        try {
          const ds = new DecompressionStream('deflate-raw');
          const writer = ds.writable.getWriter();
          writer.write(slice);
          writer.close();
          const text = await new Response(ds.readable).text();
          entries[name] = text;
        } catch {}
      }
      i = dataStart + Math.max(1, compSize);
    }
    return entries;
  }

  async function importFile(file) {
    const name = (file.name || '').toLowerCase();
    if (name.endsWith('.json')) {
      const txt = await file.text();
      const parsed = JSON.parse(txt);
      return Array.isArray(parsed) ? parsed : [];
    }
    if (name.endsWith('.xlsx')) {
      const buf = await file.arrayBuffer();
      const entries = await unzipEntries(buf);
      const doc = new DOMParser();
      const sharedStrings = [];
      if (entries['xl/sharedStrings.xml']) {
        const xml = doc.parseFromString(entries['xl/sharedStrings.xml'], 'text/xml');
        xml.querySelectorAll('si').forEach(si => {
          sharedStrings.push(si.textContent || '');
        });
      }
      const sheetKey = Object.keys(entries).find(k => /^xl\/worksheets\/sheet\d+\.xml$/i.test(k));
      if (!sheetKey) return [];
      const sxml = doc.parseFromString(entries[sheetKey], 'text/xml');
      const rows = [];
      sxml.querySelectorAll('row').forEach(r => {
        const rowVals = [];
        r.querySelectorAll('c').forEach(c => {
          const t = c.getAttribute('t');
          const v = c.querySelector('v')?.textContent || c.querySelector('is')?.textContent || '';
          if (t === 's') rowVals.push(sharedStrings[Number(v)] || '');
          else rowVals.push(v);
        });
        rows.push(rowVals);
      });
      return rowsToWords(rows);
    }
    if (name.endsWith('.docx')) {
      const buf = await file.arrayBuffer();
      const entries = await unzipEntries(buf);
      const docXml = entries['word/document.xml'];
      if (!docXml) return [];
      const xml = new DOMParser().parseFromString(docXml, 'text/xml');
      const rows = [];
      xml.querySelectorAll('tr').forEach(tr => {
        const cols = [];
        tr.querySelectorAll('tc').forEach(tc => cols.push((tc.textContent || '').trim()));
        if (cols.length) rows.push(cols);
      });
      if (!rows.length) {
        const lines = [];
        xml.querySelectorAll('p').forEach(p => {
          const t = (p.textContent || '').trim();
          if (t) lines.push(t);
        });
        return importFromText(lines.join('\n'));
      }
      return rowsToWords(rows);
    }

    const txt = await file.text();
    if (txt.includes('<Workbook') || txt.includes('<Table>')) {
      const xml = new DOMParser().parseFromString(txt, 'text/xml');
      const rows = [];
      xml.querySelectorAll('Row').forEach(r => {
        const cols = [];
        r.querySelectorAll('Cell').forEach(c => cols.push((c.textContent || '').trim()));
        rows.push(cols);
      });
      return rowsToWords(rows);
    }
    if (txt.includes('<table')) {
      const html = new DOMParser().parseFromString(txt, 'text/html');
      const rows = [];
      html.querySelectorAll('tr').forEach(tr => {
        const cols = [];
        tr.querySelectorAll('td,th').forEach(td => cols.push((td.textContent || '').trim()));
        if (cols.length) rows.push(cols);
      });
      return rowsToWords(rows);
    }
    return importFromText(txt);
  }

  function importFromText(txt) {
    const lines = (txt || '').replace(/^\uFEFF/, '').split(/\r?\n/).filter(l => l.trim());
    const rows = lines.map(line => {
      if (line.includes('|')) return line.split('|').map(s => s.trim());
      if (line.includes('\t')) return line.split('\t').map(s => s.trim());
      if (line.includes(';')) return parseCsvLine(line, ';');
      if (line.includes(',')) return parseCsvLine(line, ',');
      if (line.includes(' - ')) return line.split(' - ').map(s => s.trim());
      return [line.trim()];
    });
    return rowsToWords(rows);
  }

  return {
    exportTxt,
    exportCsv,
    exportExcelXml,
    exportWordDoc,
    exportJson,
    importFile,
    importFromText
  };
})();
