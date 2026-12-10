import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowRight, HeartPulse, MapPin } from 'lucide-react'
import { Link } from 'react-router-dom'
import { apiFailure, bloodGroups, profileKey, type BloodlinkApi } from '../../api/bloodlink'
import { PageHeading, RequestCard } from '../../components/common/WorkspaceUi'

export default function DonorDashboard({ api, displayName }: { api: BloodlinkApi; displayName: string }) {
  const cache = useQueryClient()
  const profile = useQuery({ queryKey: profileKey, queryFn: api.donorProfile, retry: false })
  const requests = useQuery({ queryKey: ['blood-requests', { size: 2 }], queryFn: () => api.bloodRequests({ size: 2 }), retry: false })
  const availability = useMutation({ mutationFn: api.donorAvailability, onSuccess: value => cache.setQueryData(profileKey, value) })
  const donor = profile.data

  return <>
    <PageHeading title="Espace donneur">Bonjour, {displayName}.</PageHeading>
    <section className="donor-hero">
      <div>
        <h2>Votre don peut changer une vie.</h2>
        <p>Consultez les demandes de sang et proposez votre aide.</p>
        <Link className="workspace-button" to="/account/donor/demandes">Découvrir les demandes <ArrowRight size={17} aria-hidden="true" /></Link>
      </div>
      <div className="donor-hero__art" aria-hidden="true"><HeartPulse size={88} strokeWidth={1.2} /></div>
    </section>
    <div className="donor-dashboard-grid">
      <section className="workspace-stack">
        <div className="workspace-section-title"><h2>Demandes récentes</h2><Link to="/account/donor/demandes">Tout voir</Link></div>
        {requests.isPending && <p role="status">Chargement des demandes…</p>}
        {requests.isError && <p>Les demandes sont temporairement indisponibles.</p>}
        {requests.data?.items.length === 0 && <p>Aucune demande ouverte.</p>}
        {requests.data?.items.map(item => <RequestCard key={item.id} item={item} />)}
      </section>
      <aside className="workspace-card">
        <h2>Mon profil donneur</h2>
        {profile.isPending && <p role="status">Chargement du profil…</p>}
        {profile.isError && <p>Le profil est temporairement indisponible.</p>}
        {donor === null && <p>Créez votre profil pour proposer votre aide.</p>}
        {donor && <>
          <p className="workspace-icon-text"><MapPin size={16} aria-hidden="true" />{donor.city} · {bloodGroups[donor.bloodType]}</p>
          <label className="workspace-check"><input type="checkbox" checked={donor.available} disabled={availability.isPending}
            onChange={event => availability.mutate(event.target.checked)} />Disponible pour aider</label>
          {availability.isError && <p role="alert">{apiFailure(availability.error, 'La disponibilité n’a pas été enregistrée.')}</p>}
        </>}
        <Link to="/account/donor/profil">Gérer mon profil</Link>
      </aside>
    </div>
  </>
}
