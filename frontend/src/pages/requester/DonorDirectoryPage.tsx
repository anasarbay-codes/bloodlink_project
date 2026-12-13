import { useQuery } from '@tanstack/react-query'
import { ArrowUpRight, Droplets, MapPin, RotateCcw, Search, UsersRound } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { apiFailure, bloodGroups, type BloodType, type BloodlinkApi } from '../../api/bloodlink'
import { BloodOptions, PageControls, PageHeading } from '../../components/common/WorkspaceUi'
import DonorProfileActions from './DonorProfileActions'
import RequesterDialog from './RequesterDialog'

function DonorDetails({ api, userId, accountId, onBack }: {
  api: BloodlinkApi; userId: number; accountId: number; onBack: () => void
}) {
  const donor = useQuery({
    queryKey: ['requester-donor', userId], queryFn: () => api.donorDetails(userId), retry: false, gcTime: 0,
  })
  return <RequesterDialog title="Profil donneur" onClose={onBack}>
    {donor.isFetching && <p role="status">Chargement du profil…</p>}
    {donor.isError && <div className="workspace-card">
      <p role="alert">{apiFailure(donor.error, 'Impossible de charger le profil donneur.')}</p>
      <button className="account-action" type="button" onClick={() => void donor.refetch()}>Réessayer</button>
    </div>}
    {donor.isSuccess && <section className="requester-detail">
      <div className="workspace-actions">
        <span className="workspace-token"><Droplets size={16} aria-hidden="true" />{bloodGroups[donor.data.bloodType]}</span>
        <div><h3>{donor.data.displayName}</h3><p className="workspace-icon-text"><MapPin size={14} aria-hidden="true" />{donor.data.city}</p></div>
      </div>
      <p>{donor.data.available ? 'Disponible pour aider' : 'Indisponible'}</p>
      {donor.data.lastDonationDate && <p>Dernier don déclaré le {donor.data.lastDonationDate}</p>}
      {!donor.isFetching && (donor.data.phone || donor.data.contactEmail ? <div className="workspace-contact requester-contact">
        <strong>Coordonnées partagées</strong>
        {donor.data.phone && <a href={`tel:${donor.data.phone.replace(/[^+\d]/g, '')}`}>{donor.data.phone}</a>}
        {donor.data.contactEmail && <a href={`mailto:${encodeURIComponent(donor.data.contactEmail)}`}>{donor.data.contactEmail}</a>}
      </div> : <p>Aucune coordonnée partagée.</p>)}
      <DonorProfileActions api={api} userId={userId} accountId={accountId} />
    </section>}
    <button className="account-action" type="button" onClick={onBack}>Retour à l’annuaire</button>
  </RequesterDialog>
}

type Filters = { bloodType?: BloodType; city?: string }

export default function DonorDirectoryPage({ api, accountId }: { api: BloodlinkApi; accountId: number }) {
  const [filters, setFilters] = useState<Filters>({})
  const [bloodType, setBloodType] = useState<BloodType | ''>('')
  const [city, setCity] = useState('')
  const [filterError, setFilterError] = useState(false)
  const [page, setPage] = useState(0)
  const [selectedId, setSelectedId] = useState<number>()
  const donors = useQuery({
    queryKey: ['requester-donors', filters, page], queryFn: () => api.donors({ ...filters, page }), retry: false, gcTime: 0,
  })

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const trimmedCity = city.trim()
    if ([...trimmedCity].length > 100) {
      setFilterError(true)
      return
    }
    setFilterError(false)
    setFilters({ bloodType: bloodType || undefined, city: trimmedCity || undefined })
    setPage(0)
  }

  return <div className="workspace-stack requester-directory">
    <PageHeading title="Trouver un donneur">Recherchez les donneurs disponibles par groupe sanguin et par ville.</PageHeading>
    <form className="workspace-card workspace-filters" onSubmit={search} onReset={() => {
      setBloodType('')
      setCity('')
      setFilterError(false)
      setFilters({})
      setPage(0)
    }}>
      <label>Groupe sanguin<select value={bloodType} onChange={event => setBloodType(event.target.value as BloodType | '')}>
        <option value="">Tous les groupes</option><BloodOptions />
      </select></label>
      <label>Ville<input value={city} onChange={event => setCity(event.target.value)} placeholder="Ex. Rabat" /></label>
      <div className="workspace-actions">
        <button className="workspace-button" type="submit"><Search size={15} aria-hidden="true" />Rechercher</button>
        <button className="account-action" type="reset"><RotateCcw size={15} aria-hidden="true" />Réinitialiser</button>
      </div>
    </form>
    {filterError && <p role="alert">La ville doit contenir au maximum 100 caractères.</p>}
    {donors.isPending && <p role="status">Chargement de l’annuaire…</p>}
    {donors.isError && <div className="workspace-card">
      <p role="alert">{apiFailure(donors.error, 'Impossible de charger l’annuaire.')}</p>
      <button className="account-action" type="button" onClick={() => void donors.refetch()}>Réessayer</button>
    </div>}
    {donors.isSuccess && <>
      {donors.data.totalElements > 0 && <p className="requester-results-count">
        <strong>{donors.data.totalElements.toLocaleString('fr-MA')}</strong> {donors.data.totalElements === 1 ? 'donneur trouvé' : 'donneurs trouvés'}
      </p>}
      {donors.data.items.length === 0 && <div className="requester-empty">
        <Droplets size={28} aria-hidden="true" /><h2>Aucun donneur trouvé pour ces filtres.</h2>
        <p>Essayez un autre groupe sanguin ou une autre ville.</p>
      </div>}
      <div className="requester-directory__cards">
        {donors.data.items.map(donor => <article className="workspace-card requester-donor-card" key={donor.userId}>
          <div className="workspace-card__top">
            <span className="requester-avatar" aria-hidden="true">
              {donor.displayName.trim().split(/\s+/).slice(0, 2).map(word => [...word][0]).join('').toLocaleUpperCase('fr')}
            </span>
            <span className="workspace-token"><Droplets size={16} aria-hidden="true" />{bloodGroups[donor.bloodType]}</span>
          </div>
          <h2>{donor.displayName}</h2>
          <p className="workspace-icon-text"><MapPin size={16} aria-hidden="true" />{donor.city}</p>
          <span className={`requester-status${donor.available ? ' requester-status--accepted' : ''}`}>
            {donor.available ? 'Disponible pour aider' : 'Indisponible'}</span>
          <div className="requester-donor-card__footer">
            <span className="workspace-icon-text"><UsersRound size={15} aria-hidden="true" />Donneur volontaire</span>
            <button type="button" className="requester-text-button" onClick={() => setSelectedId(donor.userId)}
              aria-label={`Voir le profil de ${donor.displayName}`}>Voir le profil<ArrowUpRight size={16} aria-hidden="true" /></button>
          </div>
        </article>)}
      </div>
      <PageControls result={donors.data} onPage={setPage} />
    </>}
    {selectedId !== undefined && <DonorDetails api={api} userId={selectedId} accountId={accountId} onBack={() => setSelectedId(undefined)} />}
  </div>
}
