import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { apiFailure, bloodGroups, type BloodlinkApi, type Report, type ReportStatus, type TargetType } from '../../api/bloodlink'
import { PageControls, PageHeading } from '../../components/common/WorkspaceUi'

const statusLabels: Record<ReportStatus, string> = { PENDING: 'En attente', RESOLVED: 'Traité', DISMISSED: 'Classé' }
const targetLabels: Record<TargetType, string> = { DONOR_PROFILE: 'Profil donneur', BLOOD_REQUEST: 'Demande de sang', USER: 'Compte' }

function ReportDetails({ api, report }: { api: BloodlinkApi; report: Report }) {
  const cache = useQueryClient()
  const key = ['report-target', report.id]
  const target = useQuery({ queryKey: key, queryFn: () => api.reportTarget(report.id), retry: false })
  const change = useMutation({
    mutationFn: async () => {
      const item = target.data
      if (!item) return
      if (item.type === 'USER') {
        return api.moderateAccount(item.id, item.accountStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE')
      }
      return api.moderateVisibility(item.type, item.id, !item.moderatedHidden)
    },
    onSuccess: () => cache.invalidateQueries({ queryKey: key }),
  })
  const item = target.data

  return <section className="workspace-stack">
    {target.isPending && <p role="status">Chargement de la cible…</p>}
    {target.isError && <p role="alert">{apiFailure(target.error, 'Impossible de consulter la cible.')}</p>}
    {item && <>
      <p>{item.displayName || targetLabels[item.type]} · nº {item.id}
        {item.city && ` · ${item.city}`}{item.bloodType && ` · ${bloodGroups[item.bloodType]}`}</p>
      <p>{item.type === 'USER' ? (item.accountStatus === 'ACTIVE' ? 'Compte actif' : 'Compte suspendu')
        : (item.moderatedHidden ? 'Masqué par la modération' : 'Sans masquage administratif')}
        {item.status && ` · ${item.status === 'OPEN' ? 'Ouverte' : item.status === 'CLOSED' ? 'Clôturée' : 'Annulée'}`}</p>
      {item.role !== 'ADMIN' && <div className="workspace-actions">
        <button className="account-action" type="button" disabled={change.isPending} onClick={() => change.mutate()}>
          {item.type === 'USER' ? (item.accountStatus === 'ACTIVE' ? 'Suspendre le compte' : 'Réactiver le compte')
            : (item.moderatedHidden ? 'Lever le masquage' : 'Masquer la ressource')}
        </button>
      </div>}
    </>}
    {change.isError && <p role="alert">{apiFailure(change.error, 'La modération n’a pas été enregistrée.')}</p>}
    {change.isSuccess && <p role="status">Modération mise à jour.</p>}
  </section>
}

export default function AdminReportsPage({ api }: { api: BloodlinkApi }) {
  const [status, setStatus] = useState<ReportStatus | undefined>('PENDING')
  const [page, setPage] = useState(0)
  const [selected, setSelected] = useState<number>()
  const cache = useQueryClient()
  const reports = useQuery({ queryKey: ['reports', status, page], queryFn: () => api.reports(status, page), retry: false })
  const resolve = useMutation({ mutationFn: ({ id, next }: { id: number; next: Exclude<ReportStatus, 'PENDING'> }) =>
    api.resolveReport(id, next), onSuccess: () => cache.invalidateQueries({ queryKey: ['reports'] }) })

  return <>
    <PageHeading title="Espace administration">Examinez les signalements et modérez les ressources concernées.</PageHeading>
    <div className="workspace-actions">
      <label>Statut des signalements<select value={status ?? ''} onChange={event => {
        setStatus((event.target.value || undefined) as ReportStatus | undefined)
        setPage(0)
        setSelected(undefined)
      }}>
        <option value="">Tous</option>
        {Object.entries(statusLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select></label>
    </div>
    {reports.isPending && <p role="status">Chargement des signalements…</p>}
    {reports.isError && <div className="workspace-card"><p role="alert">Le service de modération est indisponible.</p>
      <button className="account-action" type="button" onClick={() => void reports.refetch()}>Réessayer</button></div>}
    {reports.data?.items.length === 0 && <p>Aucun signalement pour ce statut.</p>}
    {resolve.isSuccess && <p role="status">Signalement mis à jour.</p>}
    {reports.data?.items.map(report => <article className="workspace-card" key={report.id}>
      <div className="workspace-card__top"><h2>{targetLabels[report.targetType]} nº {report.targetId}</h2>
        <span className="workspace-token">{statusLabels[report.status]}</span></div>
      <p className="workspace-copy">{report.reason}</p>
      <div className="workspace-actions">
        <button className="account-action" type="button" aria-expanded={selected === report.id}
          onClick={() => setSelected(selected === report.id ? undefined : report.id)}>
          {selected === report.id ? 'Fermer les détails' : 'Consulter la cible'}</button>
        {report.status === 'PENDING' && <>
          <button className="workspace-button" type="button" disabled={resolve.isPending}
            onClick={() => resolve.mutate({ id: report.id, next: 'RESOLVED' })}>Marquer traité</button>
          <button className="account-action" type="button" disabled={resolve.isPending}
            onClick={() => resolve.mutate({ id: report.id, next: 'DISMISSED' })}>Classer</button>
        </>}
      </div>
      {selected === report.id && <ReportDetails api={api} report={report} />}
      {resolve.isError && resolve.variables?.id === report.id && <p role="alert">
        {apiFailure(resolve.error, 'Impossible de traiter le signalement.')}</p>}
    </article>)}
    {reports.data && <PageControls result={reports.data} onPage={setPage} />}
  </>
}
