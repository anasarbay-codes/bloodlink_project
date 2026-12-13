import { useQuery } from '@tanstack/react-query'
import { ArrowLeftRight, ArrowRight, ArrowUpRight, CircleCheck, Heart, HeartPulse, Megaphone, Plus, Search } from 'lucide-react'
import { Link } from 'react-router-dom'
import { apiFailure, bloodGroups, type BloodlinkApi } from '../../api/bloodlink'
import { PageHeading } from '../../components/common/WorkspaceUi'
import RequesterStatus from './RequesterStatus'
import '../../styles/requester.css'

const paths = {
  directory: '/account/requester/donneurs', create: '/account/requester/creer',
  requests: '/account/requester/annonces', interactions: '/account/requester/interactions',
}
const previewSize = 6
const count = new Intl.NumberFormat('fr-MA')
const shortDate = new Intl.DateTimeFormat('fr-MA', { dateStyle: 'medium' })

async function recentInteractions(api: BloodlinkApi, accountId: number, direction: 'received' | 'sent') {
  const result = await api.interactions(direction, 0, previewSize)
  const items = result.items.filter(item => direction === 'received'
    ? item.type === 'OFFER' && item.receiverId === accountId
    : item.type === 'SOLICITATION' && item.senderId === accountId)
  return {
    total: result.totalElements,
    items: items.map(item => ({
      id: item.id, status: item.status, createdAt: item.createdAt, direction,
      participant: direction === 'received' ? item.senderDisplayName : item.receiverDisplayName,
    })),
  }
}

export default function RequesterDashboard({ api, accountId, displayName }: {
  api: BloodlinkApi; accountId: number; displayName: string
}) {
  const requests = useQuery({
    queryKey: ['requester-own-requests', accountId, 'dashboard'], retry: false,
    queryFn: async () => {
      const result = await api.ownRequests({ page: 0, size: 3 })
      return { total: result.totalElements, items: result.items.map(({ id, title, city, bloodType, status, createdAt }) =>
        ({ id, title, city, bloodType, status, createdAt })) }
    },
  })
  const donors = useQuery({
    queryKey: ['requester-donors', 'dashboard-count'], retry: false,
    queryFn: async () => (await api.donors({ page: 0, size: 1 })).totalElements,
  })
  const received = useQuery({ queryKey: ['interactions', 'received', 0, previewSize, 'dashboard', accountId], retry: false,
    queryFn: () => recentInteractions(api, accountId, 'received') })
  const sent = useQuery({ queryKey: ['interactions', 'sent', 0, previewSize, 'dashboard', accountId], retry: false,
    queryFn: () => recentInteractions(api, accountId, 'sent') })

  const activity = [received, sent].flatMap(query => query.isSuccess ? query.data.items : [])
    .sort((a, b) => Date.parse(b.createdAt) - Date.parse(a.createdAt) || b.id - a.id).slice(0, 3)
  const shortcuts = [
    { label: 'Trouver un donneur', path: paths.directory, icon: Search,
      detail: donors.isSuccess ? `${count.format(donors.data)} dans l’annuaire` : 'Annuaire des donneurs disponibles' },
    { label: 'Créer une annonce', path: paths.create, icon: Plus, detail: 'Publier une demande de sang' },
    { label: 'Mes annonces', path: paths.requests, icon: Megaphone,
      detail: requests.isSuccess ? `${count.format(requests.data.total)} au total` : 'Suivre vos demandes' },
    { label: 'Mes interactions', path: paths.interactions, icon: ArrowLeftRight, detail: 'Propositions et sollicitations' },
  ]

  return <div className="workspace-stack requester-dashboard">
    <PageHeading title="Espace demandeur">Bonjour, {displayName}.</PageHeading>
    <section className="requester-hero">
      <div className="requester-hero__copy">
        <h2>Trouvez des donneurs solidaires</h2>
        <p>Publiez une demande de sang ou consultez les profils des donneurs disponibles.</p>
        <Link className="workspace-button" to={paths.create}>Publier une annonce<ArrowRight size={18} aria-hidden="true" /></Link>
      </div>
      <div className="requester-hero__art" aria-hidden="true">
        <span className="requester-hero__heart"><Heart size={104} strokeWidth={1.2} /><HeartPulse size={53} strokeWidth={1.25} /></span>
        <Plus className="requester-hero__cross" size={24} />
      </div>
    </section>

    <nav className="requester-shortcuts" aria-label="Raccourcis demandeur">
      {shortcuts.map(({ label, path, icon: Icon, detail }) => <Link className="workspace-card requester-shortcut" key={path} to={path}>
        <span className="requester-interaction-icon"><Icon size={20} aria-hidden="true" /></span>
        <span><strong>{label}</strong><small>{detail}</small></span><ArrowUpRight size={17} aria-hidden="true" />
      </Link>)}
    </nav>

    <div className="requester-dashboard__columns">
      <div className="workspace-stack">
        <section className="workspace-card requester-quick-find">
          <span className="requester-interaction-icon"><Search size={22} aria-hidden="true" /></span>
          <h2>Trouvez un donneur volontaire</h2>
          <p>Filtrez les profils publiés par groupe sanguin et par ville.</p>
          {donors.isPending && <p role="status">Chargement de l’annuaire…</p>}
          {donors.isError && <div className="workspace-actions">
            <p role="alert">{apiFailure(donors.error, 'Le total de l’annuaire est indisponible.')}</p>
            <button className="account-action" type="button" onClick={() => void donors.refetch()}>Réessayer l’annuaire</button>
          </div>}
          {donors.isSuccess && donors.data === 0 && <p>Aucun donneur disponible pour le moment.</p>}
          <Link className="workspace-button" to={paths.directory}>Explorer l’annuaire<ArrowRight size={16} aria-hidden="true" /></Link>
        </section>

        <section className="workspace-card requester-dashboard-panel" aria-label="Interactions récentes">
          <div className="workspace-section-title"><h2>Interactions récentes</h2><Link to={paths.interactions}>Toutes les interactions</Link></div>
          {(received.isPending || sent.isPending) && <p role="status">Chargement des interactions…</p>}
          {received.isError && <div className="workspace-actions">
            <p role="alert">{apiFailure(received.error, 'Les interactions reçues sont indisponibles.')}</p>
            <button className="account-action" type="button" onClick={() => void received.refetch()}>Réessayer les interactions reçues</button>
          </div>}
          {sent.isError && <div className="workspace-actions">
            <p role="alert">{apiFailure(sent.error, 'Les interactions envoyées sont indisponibles.')}</p>
            <button className="account-action" type="button" onClick={() => void sent.refetch()}>Réessayer les interactions envoyées</button>
          </div>}
          {received.isSuccess && sent.isSuccess && activity.length === 0 && <p>
            {received.data.total + sent.data.total === 0 ? 'Aucune interaction pour le moment.'
              : 'Aucune proposition reçue ni sollicitation envoyée dans cet aperçu.'}
          </p>}
          {activity.length > 0 && <ul className="requester-dashboard-list">
            {activity.map(item => <li className="requester-activity-row" key={item.id}>
              <span className="requester-interaction-icon">{item.status === 'ACCEPTED'
                ? <CircleCheck size={19} aria-hidden="true" /> : <ArrowLeftRight size={19} aria-hidden="true" />}</span>
              <div><strong>{item.participant}</strong><p>{item.direction === 'received' ? 'Proposition reçue' : 'Sollicitation envoyée'}
                {' · '}<time dateTime={item.createdAt}>{shortDate.format(new Date(item.createdAt))}</time></p></div>
              <RequesterStatus value={item.status} />
            </li>)}
          </ul>}
        </section>
      </div>

      <section className="workspace-card requester-dashboard-panel" aria-label="Annonces récentes">
        <div className="workspace-section-title"><h2>Annonces récentes</h2><Link to={paths.requests}>Toutes mes annonces</Link></div>
        {requests.isPending && <p role="status">Chargement des annonces…</p>}
        {requests.isError && <div className="workspace-actions">
          <p role="alert">{apiFailure(requests.error, 'Les annonces récentes sont indisponibles.')}</p>
          <button className="account-action" type="button" onClick={() => void requests.refetch()}>Réessayer les annonces</button>
        </div>}
        {requests.isSuccess && (requests.data.items.length ? <ul className="requester-dashboard-list">
          {requests.data.items.map(item => <li className="requester-dashboard-request" key={item.id}>
            <strong>{item.title}</strong>
            <div className="workspace-actions"><span className="workspace-token">{bloodGroups[item.bloodType]}</span><RequesterStatus value={item.status} /></div>
            <p>{item.city} · <time dateTime={item.createdAt}>{shortDate.format(new Date(item.createdAt))}</time></p>
          </li>)}
        </ul> : <p>Vos annonces publiées apparaîtront ici.</p>)}
      </section>
    </div>
  </div>
}
