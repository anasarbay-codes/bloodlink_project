import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { ArrowLeftRight, ArrowUpRight, CalendarDays, FileText, HandHeart, Send } from 'lucide-react'
import { useId, useState, type KeyboardEvent } from 'react'
import { apiFailure, type BloodlinkApi, type Interaction, type InteractionStatus, type Page } from '../../api/bloodlink'
import { PageControls, PageHeading } from '../../components/common/WorkspaceUi'
import InteractionContactShare from './InteractionContactShare'
import RequesterDialog from './RequesterDialog'
import RequesterStatus from './RequesterStatus'

type Direction = 'received' | 'sent'
type Decision = Exclude<InteractionStatus, 'PENDING'>

const tabs = { received: 'Propositions d’aide reçues', sent: 'Sollicitations envoyées' }
const confirmations: Record<Decision, string> = {
  ACCEPTED: 'Accepter cette proposition ?', REJECTED: 'Refuser cette proposition ?', CANCELLED: 'Annuler cette sollicitation ?',
}
const date = new Intl.DateTimeFormat('fr-MA', { dateStyle: 'medium', timeStyle: 'short' })

function InteractionDetails({ api, item, direction, busy, error, onChange, onClose }: {
  api: BloodlinkApi; item: Interaction; direction: Direction; busy: boolean; error?: string
  onChange: (status: Decision) => void; onClose: () => void
}) {
  const [confirmation, setConfirmation] = useState<Decision>()
  const [contactPending, setContactPending] = useState(false)
  const otherId = direction === 'received' ? item.senderId : item.receiverId
  return <RequesterDialog title="Détails de l’interaction" onClose={onClose} busy={busy || contactPending}>
    <div className="requester-detail">
      <div className="workspace-actions">
        <span className="requester-interaction-icon"><ArrowLeftRight size={22} aria-hidden="true" /></span>
        <div><h3>{direction === 'received' ? 'Proposition d’aide' : 'Sollicitation'}</h3><RequesterStatus value={item.status} /></div>
      </div>
      <dl className="requester-metadata">
        <div><dt>Envoyée par</dt><dd>{item.senderDisplayName}</dd></div>
        <div><dt>Destinataire</dt><dd>{item.receiverDisplayName}</dd></div>
        <div><dt>Date d’envoi</dt><dd><time dateTime={item.createdAt}>{date.format(new Date(item.createdAt))}</time></dd></div>
        {item.updatedAt !== item.createdAt && <div><dt>Dernière mise à jour</dt>
          <dd><time dateTime={item.updatedAt}>{date.format(new Date(item.updatedAt))}</time></dd></div>}
        {item.bloodRequestId !== null && <div><dt>Annonce associée</dt><dd>Annonce nº {item.bloodRequestId}</dd></div>}
      </dl>
      {item.message && <div className="requester-notice"><strong>Message</strong><p className="workspace-copy">{item.message}</p></div>}
      {error && <p role="alert">{error}</p>}
      {item.status === 'PENDING' && <>
        {!confirmation && <div className="workspace-actions">
          {direction === 'received' ? <>
            <button className="workspace-button" type="button" disabled={busy} onClick={() => setConfirmation('ACCEPTED')}>Accepter</button>
            <button className="account-action" type="button" disabled={busy} onClick={() => setConfirmation('REJECTED')}>Refuser</button>
          </> : <button className="account-action" type="button" disabled={busy}
            onClick={() => setConfirmation('CANCELLED')}>Annuler l’envoi</button>}
        </div>}
        {confirmation && <section className="requester-action-form" aria-label="Confirmer la décision">
          <h3>{confirmations[confirmation]}</h3>
          <p>{confirmation === 'ACCEPTED' ? 'L’acceptation ne partage aucune coordonnée automatiquement.' : 'Cette décision est définitive.'}</p>
          <div className="workspace-actions">
            <button className="workspace-button" type="button" disabled={busy} onClick={() => onChange(confirmation)}>Confirmer</button>
            <button className="account-action" type="button" disabled={busy} onClick={() => setConfirmation(undefined)}>Revenir</button>
          </div>
        </section>}
      </>}
      {item.status === 'ACCEPTED' && <InteractionContactShare api={api} id={item.id} otherId={otherId} onPending={setContactPending} />}
    </div>
  </RequesterDialog>
}

export default function RequesterInteractionsPage({ api, accountId }: { api: BloodlinkApi; accountId: number }) {
  const [direction, setDirection] = useState<Direction>('received')
  const [page, setPage] = useState(0)
  const [selectedId, setSelectedId] = useState<number>()
  const sectionId = useId()
  const cache = useQueryClient()
  const queryKey = ['interactions', direction, page]
  const interactions = useQuery({ queryKey, queryFn: () => api.interactions(direction, page), retry: false })
  const change = useMutation({
    mutationFn: ({ id, status }: { id: number; status: Decision }) => api.changeInteraction(id, status),
    retry: false,
    onSuccess: async result => {
      await cache.cancelQueries({ queryKey, exact: true })
      cache.setQueryData<Page<Interaction>>(queryKey, previous => previous && {
        ...previous, items: previous.items.map(item => item.id === result.id ? result : item),
      })
      void cache.invalidateQueries({ queryKey: ['interactions'], refetchType: 'none' })
    },
    onError: error => {
      const status = isAxiosError(error) ? error.response?.status : undefined
      if (status === 401 || status === 403 || status === 404 || status === 409) {
        void cache.invalidateQueries({ queryKey: ['interactions'] })
      }
    },
  })
  const result = interactions.isSuccess ? interactions.data : undefined
  const items = result?.items.filter(item => direction === 'received'
    ? item.type === 'OFFER' && item.receiverId === accountId
    : item.type === 'SOLICITATION' && item.senderId === accountId) ?? []
  const selected = items.find(item => item.id === selectedId)
  const changeError = change.isError ? apiFailure(change.error, 'Impossible de modifier cette interaction.') : undefined

  function selectTab(next: Direction) {
    if (next === direction) return
    change.reset()
    setDirection(next)
    setSelectedId(undefined)
    setPage(0)
  }

  function tabKey(event: KeyboardEvent<HTMLButtonElement>, current: Direction) {
    let next: Direction
    if (event.key === 'Home') next = 'received'
    else if (event.key === 'End') next = 'sent'
    else if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') next = current === 'received' ? 'sent' : 'received'
    else return
    event.preventDefault()
    selectTab(next)
    document.getElementById(`${sectionId}-${next}`)?.focus()
  }

  return <div className="workspace-stack requester-interactions">
    <PageHeading title="Mes interactions">Suivez les propositions reçues et les sollicitations envoyées.</PageHeading>
    <div className="requester-tabs" role="tablist" aria-label="Type d’interaction">
      {(['received', 'sent'] as const).map(tab => <button key={tab} id={`${sectionId}-${tab}`} type="button" role="tab"
        aria-selected={direction === tab} aria-controls={`${sectionId}-panel`} tabIndex={direction === tab ? 0 : -1}
        onClick={() => selectTab(tab)} onKeyDown={event => tabKey(event, tab)}>
        {tab === 'received' ? <HandHeart size={17} aria-hidden="true" /> : <Send size={17} aria-hidden="true" />}{tabs[tab]}
      </button>)}
    </div>
    <section id={`${sectionId}-panel`} role="tabpanel" aria-labelledby={`${sectionId}-${direction}`} className="workspace-stack">
      {interactions.isPending && <p role="status">Chargement des interactions…</p>}
      {interactions.isError && <div className="workspace-card">
        <p role="alert">{apiFailure(interactions.error, 'Impossible de charger les interactions.')}</p>
        <button className="account-action" type="button" onClick={() => void interactions.refetch()}>Réessayer</button>
      </div>}
      {changeError && !selected && <p role="alert">{changeError}</p>}
      {result && items.length === 0 && <div className="requester-empty">
        <ArrowLeftRight size={30} aria-hidden="true" />
        <h2>{direction === 'received' ? 'Aucune proposition sur cette page' : 'Aucune sollicitation sur cette page'}</h2>
        {result.page + 1 < result.totalPages && <p>D’autres pages d’interactions sont disponibles.</p>}
      </div>}
      {items.map(item => <article className="workspace-card requester-interaction-card" key={item.id}>
        <span className="requester-interaction-icon"><ArrowLeftRight size={22} aria-hidden="true" /></span>
        <div className="requester-interaction-person">
          <h2>{direction === 'received' ? item.senderDisplayName : item.receiverDisplayName}</h2>
          <p className="workspace-icon-text"><CalendarDays size={15} aria-hidden="true" />
            <time dateTime={item.createdAt}>{date.format(new Date(item.createdAt))}</time></p>
          {item.bloodRequestId !== null && <p className="workspace-icon-text"><FileText size={15} aria-hidden="true" />
            Annonce nº {item.bloodRequestId}</p>}
        </div>
        <RequesterStatus value={item.status} />
        <button className="account-action" type="button" onClick={() => { change.reset(); setSelectedId(item.id) }}>
          Voir les détails<ArrowUpRight size={16} aria-hidden="true" /></button>
      </article>)}
      {result && <PageControls result={result} onPage={next => { setPage(next); setSelectedId(undefined); change.reset() }} />}
    </section>
    {selected && <InteractionDetails key={selected.id} api={api} item={selected} direction={direction}
      busy={change.isPending} error={changeError}
      onChange={status => { if (!change.isPending && selected.status === 'PENDING') change.mutate({ id: selected.id, status }) }}
      onClose={() => { if (!change.isPending) { change.reset(); setSelectedId(undefined) } }} />}
  </div>
}
