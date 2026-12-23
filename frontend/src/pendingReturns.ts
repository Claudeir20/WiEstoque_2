import type { Movement, Router } from "./api"

export function pendingReturns(routers: Router[], movements: Movement[]) {
  return routers.filter(r => r.status === "OUT_OF_STOCK").map(router => {
    const history = movements.filter(m => m.items.some(i => i.routerId === router.id)).sort((a,b) => b.date.localeCompare(a.date))
    const latest = history[0]
    const tied = latest && history.filter(m => m.date === latest.date)
    const identified = latest?.type === "WITHDRAWAL" && tied?.every(m => m.type === latest.type && m.technicianId === latest.technicianId)
    return {
      router,
      technicianId: identified ? latest.technicianId : null,
      technicianName: identified ? latest.technicianName : null,
      since: identified ? latest.date : null,
      clientCode: identified ? latest.items.find(i => i.routerId === router.id)?.clientCode?.trim() || null : null,
    }
  })
}

export function lastReturns(routers: Router[], movements: Movement[]) {
  const result = new Map<string, { technicianName: string; date: string; reason: string }>()
  for (const router of routers.filter(r => r.status === "IN_STOCK")) {
    const latest = movements.filter(m => m.items.some(i => i.routerId === router.id)).sort((a,b) => b.date.localeCompare(a.date))[0]
    if (latest?.type === "RETURN") result.set(router.id, { technicianName: latest.technicianName, date: latest.date, reason: latest.observation?.trim() || "" })
  }
  return result
}
