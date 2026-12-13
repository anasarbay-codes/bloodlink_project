import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { ArrowLeft, ArrowUpRight, Building2, Droplets, EyeOff, MapPin, Megaphone, Pencil, Plus, ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { apiFailure, bloodGroups, type BloodlinkApi, type RequestOwn, type RequestStatus,
  type RequestWrite } from '../../api/bloodlink'
import { PageControls, PageHeading } from '../../components/common/WorkspaceUi'
import RequestForm from './RequestForm'
import RequesterDialog from './RequesterDialog'
import RequesterStatus from './RequesterStatus'

type FinalStatus = Exclude<RequestStatus, 'OPEN'>
type RequestChange = { request: RequestWrite } | { status: FinalStatus }

const finishLabels = { CLOSED: 'Clôturer', CANCELLED: 'Annuler' }

function RequestSummary({ request }: { request: RequestOwn }) {
  return <>
    <div className="workspace-card__top">
      <span className="workspace-token"><Droplets size={16} aria-hidden="true" />{bloodGroups[request.bloodType]}</span>
      <RequesterStatus value={request.status} />
    </div>
    <h3>{request.title}</h3>
    <p className="workspace-icon-text"><MapPin size={15} aria-hidden="true" />{request.city}
      {request.collectionCenter && <><Building2 size={15} aria-hidden="true" />{request.collectionCenter}</>}</p>
    <div className="workspace-actions">
      <span className={`workspace-token${request.urgencyLevel === 'URGENT' ? ' workspace-token--urgent' : ''}`}>
        {request.urgencyLevel === 'URGENT' ? 'Urgente' : 'Non urgente'}
      </span>
      <span className="workspace-icon-text requester-moderation">
        {request.moderatedHidden ? <EyeOff size={15} aria-hidden="true" /> : <ShieldCheck size={15} aria-hidden="true" />}
        {request.moderatedHidden ? 'Masquée par la modération' : 'Non masquée par la modération'}
      </span>
    </div>
  </>
}

function OwnRequestDetails({ api, accountId, id, onBack }: {
  api: BloodlinkApi; accountId: number; id: number; onBack: () => void
}) {
  const cache = useQueryClient()
  const [editing, setEditing] = useState(false)
  const [confirmation, setConfirmation] = useState<FinalStatus>()
  const detailKey = ['requester-own-request', accountId, id]
  const detail = useQuery({
    queryKey: detailKey,
    queryFn: async () => {
      const request = await api.requestDetails(id)
      // The same endpoint may return a public view of another user's request.
      return 'moderatedHidden' in request && request.requesterId === accountId ? request : null
    },
    retry: false,
    gcTime: 0,
  })
  const change = useMutation({
    mutationFn: (input: RequestChange) => 'request' in input
      ? api.updateRequest(id, input.request) : api.finishRequest(id, input.status),
    gcTime: 0,
    onSuccess: async request => {
      await cache.cancelQueries({ queryKey: detailKey })
      cache.setQueryData(detailKey, request)
      void cache.invalidateQueries({ queryKey: ['requester-own-requests'] })
    },
    onError: error => {
      const status = isAxiosError(error) ? error.response?.status : undefined
      if (status === 404 || status === 409) {
        setConfirmation(undefined)
        void cache.invalidateQueries({ queryKey: detailKey })
        void cache.invalidateQueries({ queryKey: ['requester-own-requests'] })
      }
    },
  })
  const request = detail.isSuccess ? detail.data : undefined
  const showEditor = editing && request?.status === 'OPEN'
  const canChange = request?.status === 'OPEN' && !detail.isFetching
  const changeError = change.isError ? apiFailure(change.error, 'La modification n’a pas pu être confirmée.') : undefined

  function save(input: RequestChange) {
    if (!canChange || change.isPending) return
    change.mutate(input, { onSuccess: () => {
      setEditing(false)
      setConfirmation(undefined)
    } })
  }

  return <RequesterDialog title="Détail de l’annonce" onClose={onBack} busy={change.isPending} wide={showEditor}>
    {detail.isPending && <p role="status">Chargement de l’annonce…</p>}
    {detail.isError && <div className="workspace-card">
      <p role="alert">{apiFailure(detail.error, 'Impossible de charger cette annonce.')}</p>
      <button className="account-action" type="button" onClick={() => void detail.refetch()}>Réessayer</button>
    </div>}
    {request === null && <p role="alert">Cette annonce est introuvable ou inaccessible.</p>}
    {request && !showEditor && <section className="requester-detail">
      <RequestSummary request={request} />
      {request.description && <div className="requester-notice"><strong>Description</strong><p className="workspace-copy">{request.description}</p></div>}
      <div className="workspace-contact requester-contact">
        <strong>{request.shareContact ? 'Partage des coordonnées autorisé' : 'Partage des coordonnées désactivé'}</strong>
        {request.phone && <p>{request.phone}</p>}
        {request.contactEmail && <p>{request.contactEmail}</p>}
      </div>
      {request.status === 'OPEN' && !editing && !confirmation && <div className="workspace-actions">
        <button className="workspace-button" type="button" disabled={!canChange}
          onClick={() => { change.reset(); setEditing(true) }}><Pencil size={16} aria-hidden="true" />Modifier</button>
        <button className="account-action" type="button" disabled={!canChange}
          onClick={() => { change.reset(); setConfirmation('CLOSED') }}>Clôturer l’annonce</button>
        <button className="account-action" type="button" disabled={!canChange}
          onClick={() => { change.reset(); setConfirmation('CANCELLED') }}>Annuler l’annonce</button>
      </div>}
    </section>}
    {change.isSuccess && <p className="requester-notice" role="status">{change.data.status === 'OPEN'
      ? 'Annonce mise à jour.' : change.data.status === 'CLOSED' ? 'Annonce clôturée.' : 'Annonce annulée.'}</p>}
    {changeError && !showEditor && <p role="alert">{changeError}</p>}
    {showEditor && <RequestForm initial={request} pending={change.isPending || detail.isFetching}
      error={changeError} onSubmit={values => save({ request: values })}
      onCancel={() => { change.reset(); setEditing(false) }} />}
    {confirmation && request?.status === 'OPEN' && <section className="requester-action-form" aria-labelledby="request-confirmation">
      <h2 id="request-confirmation">{finishLabels[confirmation]} cette annonce ?</h2>
      <p>Cette action est définitive. Les interactions liées encore en attente seront annulées.</p>
      <div className="workspace-actions">
        <button className="workspace-button" type="button" disabled={!canChange || change.isPending}
          onClick={() => save({ status: confirmation })}>
          {confirmation === 'CLOSED' ? 'Confirmer la clôture' : 'Confirmer l’annulation'}
        </button>
        <button className="account-action" type="button" disabled={change.isPending}
          onClick={() => { change.reset(); setConfirmation(undefined) }}>Revenir</button>
      </div>
    </section>}
    <button className="account-action" type="button" onClick={onBack} disabled={change.isPending}>
      <ArrowLeft size={16} aria-hidden="true" />Retour à mes annonces
    </button>
  </RequesterDialog>
}

export default function OwnRequestsPage({ api, accountId }: { api: BloodlinkApi; accountId: number }) {
  const [page, setPage] = useState(0)
  const [selectedId, setSelectedId] = useState<number>()
  const requests = useQuery({
    queryKey: ['requester-own-requests', accountId, page], queryFn: () => api.ownRequests({ page }), retry: false, gcTime: 0,
  })

  function cards(items: RequestOwn[]) {
    return <div className="workspace-card-grid">
      {items.map(request => <article className="workspace-card requester-announcement" key={request.id}>
        <RequestSummary request={request} />
        <button className="requester-text-button" type="button" onClick={() => setSelectedId(request.id)}
          aria-label={`Voir le détail de ${request.title}`}>Voir le détail<ArrowUpRight size={16} aria-hidden="true" /></button>
      </article>)}
    </div>
  }

  return <div className="workspace-stack requester-announcements">
    <div className="requester-page-head">
      <PageHeading title="Mes annonces">Gérez vos annonces ouvertes et retrouvez les demandes terminées.</PageHeading>
      <Link className="workspace-button" to="/account/requester/creer"><Plus size={17} aria-hidden="true" />Créer une annonce</Link>
    </div>
    {requests.isPending && <p role="status">Chargement de vos annonces…</p>}
    {requests.isError && <div className="workspace-card">
      <p role="alert">{apiFailure(requests.error, 'Impossible de charger vos annonces.')}</p>
      <button className="account-action" type="button" onClick={() => void requests.refetch()}>Réessayer</button>
    </div>}
    {requests.isSuccess && <>
      {requests.data.totalElements === 0 && <div className="requester-empty">
        <Megaphone size={28} aria-hidden="true" /><h2>Vous n’avez encore publié aucune annonce.</h2>
        <Link className="account-action" to="/account/requester/creer">Créer ma première annonce</Link>
      </div>}
      {requests.data.totalElements > 0 && <>
        <section className="workspace-stack">
          <h2 className="requester-list-heading">Annonces ouvertes</h2>
          {requests.data.items.some(request => request.status === 'OPEN')
            ? cards(requests.data.items.filter(request => request.status === 'OPEN')) : <p>Aucune annonce ouverte sur cette page.</p>}
        </section>
        <section className="workspace-stack">
          <h2 className="requester-list-heading">Historique</h2>
          {requests.data.items.some(request => request.status !== 'OPEN')
            ? cards(requests.data.items.filter(request => request.status !== 'OPEN')) : <p>Aucune annonce clôturée ou annulée sur cette page.</p>}
        </section>
      </>}
      <PageControls result={requests.data} onPage={setPage} />
    </>}
    {selectedId !== undefined && <OwnRequestDetails key={selectedId} api={api} accountId={accountId} id={selectedId}
      onBack={() => setSelectedId(undefined)} />}
  </div>
}
