/** 前端生成 CSV 并下载（带 BOM，避免 Excel 打开乱码） */
export function downloadCsv(rows: (string | number | null | undefined)[][], fileName: string): void {
  const content = rows
    .map((row) =>
      row
        .map((cell) => {
          const text = cell === null || cell === undefined ? '' : String(cell)
          return `"${text.replace(/"/g, '""')}"`
        })
        .join(',')
    )
    .join('\r\n')
  const blob = new Blob([`\ufeff${content}`], { type: 'text/csv;charset=utf-8' })
  const link = document.createElement('a')
  const href = URL.createObjectURL(blob)
  link.href = href
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(href)
}
