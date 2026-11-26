// Mise en forme du temps, en français : dates du back et durées en minutes.

// Date (texte ISO du back) : 'court' → « 11 sept. 2026 », 'long' → « 11 septembre 2026 » ; absente → ''
export function formaterDate(iso?: string | null, style: 'court' | 'long' = 'court') {
  if (!iso) return ''
  return new Date(iso).toLocaleDateString('fr-FR', { day: 'numeric', month: style === 'court' ? 'short' : 'long', year: 'numeric' })
}

// Durée en minutes, lisible : 95 → « 1 h 35 min », 40 → « 40 min », 120 → « 2 h » ; 0 ou absente → ''
export function formaterDuree(minutes?: number | null) {
  if (!minutes) return ''
  const heures = Math.floor(minutes / 60)
  const reste = minutes % 60
  if (!heures) return `${reste} min`
  return reste ? `${heures} h ${reste} min` : `${heures} h`
}
