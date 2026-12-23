// Datas no formato do campo <input type="date"> (AAAA-MM-DD), no fuso do navegador.
export const MAX_DAYS_BACK = 30

export function dateInput(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, "0")
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function movementDateRange(now = new Date()) {
  const min = new Date(now)
  min.setDate(min.getDate() - MAX_DAYS_BACK)
  return { min: dateInput(min), max: dateInput(now) }
}

export function movementDateError(value: string, now = new Date()): string {
  const { min, max } = movementDateRange(now)
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return "Informe a data da movimentação."
  if (value > max) return "A data da movimentação não pode ser futura."
  if (value < min) return `A data da movimentação pode ser de até ${MAX_DAYS_BACK} dias atrás.`
  return ""
}

export function formatDateInput(value: string): string {
  return value.split("-").reverse().join("/")
}
