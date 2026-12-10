import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { apiFailure, type BloodlinkApi, type InteractionStatus } from '../../api/bloodlink'
import { PageControls, PageHeading } from '../../components/common/WorkspaceUi'

const statuses: Record<InteractionStatus, string> = {
  PENDING: 'En attente', ACCEPTED: 'Acceptée', REJECTED: 'Refusée', CANCELLED: 'Annulée',
}
const shortDate = new Intl.DateTimeFormat('fr-MA', { dateStyle: 'medium' })

export default function DonorInteractionsPage({ api }: { api: BloodlinkApi }) {
  const [direction, setDirection] = useState<'received' | 'sent'>('received')
  const [page, setPage] = useState(0)
  const cache = useQueryClient()
  const interactions = useQuery({ queryKey: ['interactions', direction, page], queryFn: () => api.interactions(direction, page), retry: false })
  const mutation = useMutation({ mutationFn: ({ id, status }: { id: number; status: Exclude<InteractionStatus, 'PENDING'> }) =>
    api.changeInteraction(id, status), onSuccess: () => cache.invalidateQueries({ queryKey: ['interactions'] }) })

  return <>
    <PageHeading title="Mes interactions">Consultez vos offres et vos sollicitations.</PageHeading>
    <div className="workspace-actions" role="group" aria-label="Sens des interactions">
      {(['received', 'sent'] as const).map(option => <button key={option} className="account-action" type="button"
        aria-pressed={direction === option} onClick={() => { setDirection(option); setPage(0); mutation.reset() }}>
        {option === 'received' ? 'Reçues' : 'Envoyées'}
      </button>)}
    </div>
    {interactions.isPending && <p role="status">Chargement des interactions…</p>}
    {interactions.isError && <div className="workspace-card"><p role="alert">Les interactions sont indisponibles.</p>
      <button className="account-action" type="button" onClick={() => void interactions.refetch()}>Réessayer</button></div>}
    {interactions.data?.items.length === 0 && <p>Aucune interaction {direction === 'received' ? 'reçue' : 'envoyée'}.</p>}
    {interactions.data?.items.map(item => <article className="workspace-card" key={item.id}>
      <div className="workspace-card__top">
        <h2>{direction === 'received' ? item.senderDisplayName : item.receiverDisplayName}</h2>
        <span className="workspace-token">{statuses[item.status]}</span>
      </div>
      <p>{item.type === 'OFFER' ? 'Offre d’aide' : 'Sollicitation'} · {shortDate.format(new Date(item.createdAt))}
        {item.bloodRequestId !== null && ` · Demande nº ${item.bloodRequestId}`}</p>
      {item.message && <p className="workspace-copy">{item.message}</p>}
      {item.status === 'PENDING' && <div className="workspace-actions">
        {direction === 'received' ? <>
          <button className="workspace-button" type="button" disabled={mutation.isPending}
            onClick={() => mutation.mutate({ id: item.id, status: 'ACCEPTED' })}>Accepter</button>
          <button className="account-action" type="button" disabled={mutation.isPending}
            onClick={() => mutation.mutate({ id: item.id, status: 'REJECTED' })}>Refuser</button>
        </> : <button className="account-action" type="button" disabled={mutation.isPending}
          onClick={() => mutation.mutate({ id: item.id, status: 'CANCELLED' })}>Annuler l’envoi</button>}
      </div>}
      {mutation.isError && mutation.variables?.id === item.id && <p role="alert">
        {apiFailure(mutation.error, 'Impossible de modifier cette interaction.')}</p>}
    </article>)}
    {interactions.data && <PageControls result={interactions.data} onPage={setPage} />}
  </>
}
