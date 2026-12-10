import type { PropsWithChildren, ReactNode } from 'react'
import { Droplets, MapPin } from 'lucide-react'
import { bloodGroups, type BloodRequest, type Page } from '../../api/bloodlink'

export function PageHeading({ title, children }: PropsWithChildren<{ title: string }>) {
  return <header className="workspace-heading"><h1>{title}</h1>{children && <p>{children}</p>}</header>
}

export function PageControls({ result, onPage }: { result: Page<unknown>; onPage: (page: number) => void }) {
  if (result.totalPages < 2 && result.page === 0) return null
  return <nav className="workspace-actions" aria-label="Pagination">
    <button className="account-action" type="button" disabled={result.page === 0}
      onClick={() => onPage(result.page - 1)}>Précédente</button>
    <span>Page {result.page + 1} sur {result.totalPages || 1}</span>
    <button className="account-action" type="button" disabled={result.page + 1 >= result.totalPages}
      onClick={() => onPage(result.page + 1)}>Suivante</button>
  </nav>
}

export function BloodOptions() {
  return <>{Object.entries(bloodGroups).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</>
}

export function RequestCard({ item, actions }: { item: BloodRequest; actions?: ReactNode }) {
  return <article className="workspace-card">
    <div className="workspace-card__top">
      <span className="workspace-token"><Droplets size={16} aria-hidden="true" />{bloodGroups[item.bloodType]}</span>
      {item.urgencyLevel === 'URGENT' && <span className="workspace-token workspace-token--urgent">Urgent</span>}
    </div>
    <h3>{item.title}</h3>
    <p className="workspace-icon-text"><MapPin size={16} aria-hidden="true" />{item.city}</p>
    {item.collectionCenter && <p>{item.collectionCenter}</p>}
    {item.description && <p className="workspace-copy">{item.description}</p>}
    {(item.phone || item.contactEmail) && <div className="workspace-contact">
      <strong>Coordonnées partagées</strong>
      {item.phone && <a href={`tel:${item.phone.replace(/[^+\d]/g, '')}`}>{item.phone}</a>}
      {item.contactEmail && <a href={`mailto:${encodeURIComponent(item.contactEmail)}`}>{item.contactEmail}</a>}
    </div>}
    {actions}
  </article>
}
