import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { HeartPulse, ShieldCheck } from 'lucide-react'
import { apiFailure, type BloodlinkApi } from '../../api/bloodlink'
import { PageHeading } from '../../components/common/WorkspaceUi'
import RequestForm from './RequestForm'

export default function CreateRequestPage({ api }: { api: BloodlinkApi }) {
  const cache = useQueryClient()
  const navigate = useNavigate()
  const create = useMutation({
    mutationFn: api.createRequest,
    gcTime: 0,
    onSuccess: () => { void cache.invalidateQueries({ queryKey: ['requester-own-requests'] }) },
  })

  return <div className="workspace-stack requester-create">
    <PageHeading title="Créer une annonce">Votre demande est publiée dès sa validation.</PageHeading>
    <div className="requester-create__columns">
      <RequestForm pending={create.isPending}
        error={create.isError ? apiFailure(create.error, 'La publication n’a pas pu être confirmée.') : undefined}
        onSubmit={request => create.mutate(request, { onSuccess: () => void navigate('/account/requester/annonces', { replace: true }) })} />
      <aside className="workspace-stack" aria-label="Conseils de publication">
        <section className="workspace-card requester-advice">
          <span className="requester-interaction-icon"><HeartPulse size={22} aria-hidden="true" /></span>
          <h2>Une demande claire</h2>
          <p>Indiquez le groupe recherché, la ville et le centre de collecte si vous le connaissez.</p>
        </section>
        <section className="workspace-card">
          <h2 className="workspace-icon-text"><ShieldCheck size={20} aria-hidden="true" />Vos informations</h2>
          <p>Dans la description, évitez le nom du patient, les diagnostics et les données médicales sensibles.</p>
        </section>
      </aside>
    </div>
  </div>
}
