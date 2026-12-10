import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { apiFailure, profileKey, type BloodType, type BloodlinkApi, type Urgency } from '../../api/bloodlink'
import { BloodOptions, PageControls, PageHeading, RequestCard } from '../../components/common/WorkspaceUi'

type Filters = { bloodType?: BloodType; city?: string; urgencyLevel?: Urgency }

export default function BloodRequestsPage({ api, userId }: { api: BloodlinkApi; userId: number }) {
  const [filters, setFilters] = useState<Filters>({})
  const [page, setPage] = useState(0)
  const [reportId, setReportId] = useState<number>()
  const cache = useQueryClient()
  const requests = useQuery({ queryKey: ['blood-requests', filters, page], queryFn: () => api.bloodRequests({ ...filters, page }), retry: false })
  const profile = useQuery({ queryKey: profileKey, queryFn: api.donorProfile, retry: false })
  const offer = useMutation({ mutationFn: api.sendOffer, onSuccess: () => cache.invalidateQueries({ queryKey: ['interactions'] }) })
  const report = useMutation({ mutationFn: ({ id, reason }: { id: number; reason: string }) => api.report('BLOOD_REQUEST', id, reason),
    onSuccess: () => setReportId(undefined) })

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setFilters({ bloodType: (form.get('bloodType') || undefined) as BloodType | undefined,
      city: String(form.get('city')).trim() || undefined, urgencyLevel: (form.get('urgencyLevel') || undefined) as Urgency | undefined })
    setReportId(undefined)
    setPage(0)
  }

  function submitReport(event: FormEvent<HTMLFormElement>, id: number) {
    event.preventDefault()
    report.mutate({ id, reason: String(new FormData(event.currentTarget).get('reason')).trim() })
  }

  return <>
    <PageHeading title="Demandes de sang">Trouvez une demande ouverte par groupe sanguin, ville ou urgence.</PageHeading>
    <form className="workspace-card workspace-filters" onSubmit={search}>
      <label>Groupe sanguin<select name="bloodType"><option value="">Tous</option><BloodOptions /></select></label>
      <label>Ville<input name="city" maxLength={100} placeholder="Ex. Rabat" /></label>
      <label>Urgence<select name="urgencyLevel"><option value="">Toutes</option><option value="URGENT">Urgente</option>
        <option value="NORMAL">Ordinaire</option></select></label>
      <button className="workspace-button" type="submit">Rechercher</button>
    </form>
    {profile.data === null && <p>Pour proposer votre aide, <Link to="/account/donor/profil">créez votre profil donneur</Link>.</p>}
    {profile.data?.moderatedHidden && <p>Votre profil est masqué par la modération. Les offres sont indisponibles.</p>}
    {profile.isError && <p>Votre profil est momentanément indisponible. <Link to="/account/donor/profil">Vérifier mon profil</Link></p>}
    {requests.isPending && <p role="status">Chargement des demandes…</p>}
    {requests.isError && <div className="workspace-card"><p role="alert">Les demandes de sang sont indisponibles. Réessayez plus tard.</p>
      <button className="account-action" type="button" onClick={() => void requests.refetch()}>Réessayer</button></div>}
    {requests.data?.items.length === 0 && <p>Aucune demande pour ces filtres.</p>}
    {report.isSuccess && <p role="status">Signalement envoyé.</p>}
    <div className="workspace-card-grid">
      {requests.data?.items.map(item => <RequestCard key={item.id} item={item} actions={<>
        <div className="workspace-actions">
          {item.requesterId !== userId && <button className="workspace-button" type="button"
            disabled={!profile.data || profile.data.moderatedHidden || offer.isPending || (offer.isSuccess && offer.variables === item.id)}
            onClick={() => offer.mutate(item.id)}>{offer.isSuccess && offer.variables === item.id ? 'Proposition envoyée' : 'Proposer mon aide'}</button>}
          <button className="account-action" type="button" disabled={report.isPending}
            onClick={() => { report.reset(); setReportId(reportId === item.id ? undefined : item.id) }}>
            {reportId === item.id ? 'Fermer le signalement' : 'Signaler'}</button>
        </div>
        {offer.isError && offer.variables === item.id && <p role="alert">{apiFailure(offer.error, 'Impossible d’envoyer la proposition.')}</p>}
        {reportId === item.id && <form className="workspace-stack" onSubmit={event => submitReport(event, item.id)}>
          <label>Motif du signalement<textarea name="reason" maxLength={500} required /></label>
          <button className="workspace-button" type="submit" disabled={report.isPending}>Envoyer le signalement</button>
          {report.isError && <p role="alert">{apiFailure(report.error, 'Impossible d’envoyer le signalement.')}</p>}
        </form>}
      </>} />)}
    </div>
    {requests.data && <PageControls result={requests.data} onPage={next => { setReportId(undefined); setPage(next) }} />}
  </>
}
