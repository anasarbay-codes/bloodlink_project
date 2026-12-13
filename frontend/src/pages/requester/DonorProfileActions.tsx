import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Flag, Send } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { apiErrorCode, apiFailure, type BloodlinkApi } from '../../api/bloodlink'
import { PageControls } from '../../components/common/WorkspaceUi'

function SolicitationForm({ api, userId, onCancel, onSent }: {
  api: BloodlinkApi; userId: number; onCancel: () => void; onSent: () => void
}) {
  const [page, setPage] = useState(0)
  const [announcement, setAnnouncement] = useState<{ id: number; title: string }>()
  const [validation, setValidation] = useState(false)
  const cache = useQueryClient()
  const own = useQuery({
    queryKey: ['requester-solicitation-requests', page], queryFn: () => api.ownRequests({ page }), retry: false, gcTime: 0,
  })
  const send = useMutation({
    mutationFn: (message: string) => api.sendSolicitation(userId, message || undefined, announcement?.id),
    retry: false,
    onSuccess: () => { void cache.invalidateQueries({ queryKey: ['interactions', 'sent'] }) },
  })
  const choices = own.isSuccess ? own.data.items.filter(item => item.status === 'OPEN' && !item.moderatedHidden) : []
  const code = apiErrorCode(send.error)
  const error = code === 'DUPLICATE_INTERACTION' ? 'Une sollicitation identique est déjà en attente.'
    : code === 'SELF_INTERACTION' ? 'Vous ne pouvez pas solliciter votre propre profil.'
    : code === 'NOT_FOUND' ? 'Le profil donneur ou l’annonce choisie est introuvable ou inaccessible.'
    : apiFailure(send.error, 'L’envoi de la sollicitation n’a pas pu être confirmé.')

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (send.isPending) return
    const message = String(new FormData(event.currentTarget).get('message') ?? '').trim()
    if ([...message].length > 500) {
      setValidation(true)
      return
    }
    setValidation(false)
    send.mutate(message, { onSuccess: onSent })
  }

  return <form className="requester-action-form" onSubmit={submit}>
    <h3>Envoyer une sollicitation</h3>
    <fieldset disabled={send.isPending}>
      <label>Annonce associée (facultative)
        <select value={announcement?.id ?? ''} onChange={event => {
          setAnnouncement(choices.find(item => item.id === Number(event.target.value)))
        }}>
          <option value="">Sans annonce associée</option>
          {announcement && !choices.some(item => item.id === announcement.id)
            && <option value={announcement.id}>{announcement.title}</option>}
          {choices.map(item => <option key={item.id} value={item.id}>{item.title}</option>)}
        </select>
      </label>
      {own.isPending && <p role="status">Chargement des annonces…</p>}
      {own.isError && <div className="workspace-actions">
        <p>Vos annonces sont indisponibles.</p>
        <button className="account-action" type="button" onClick={() => void own.refetch()}>Réessayer</button>
      </div>}
      {own.isSuccess && choices.length === 0 && <p>Aucune annonce associable sur cette page.</p>}
      {own.isSuccess && <PageControls result={own.data} onPage={setPage} />}
      <label>Message (facultatif)<textarea name="message" rows={3} /></label>
      <div className="workspace-actions">
        <button className="workspace-button" type="submit"><Send size={16} aria-hidden="true" />Envoyer</button>
        <button className="account-action" type="button" onClick={onCancel}>Annuler</button>
      </div>
    </fieldset>
    {validation && <p role="alert">Le message doit contenir au maximum 500 caractères.</p>}
    {!validation && send.isError && <p role="alert">{error}</p>}
  </form>
}

function ReportForm({ api, userId, onCancel, onSent }: {
  api: BloodlinkApi; userId: number; onCancel: () => void; onSent: () => void
}) {
  const [validation, setValidation] = useState(false)
  const report = useMutation({ mutationFn: (reason: string) => api.report('DONOR_PROFILE', userId, reason), retry: false })
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (report.isPending) return
    const reason = String(new FormData(event.currentTarget).get('reason') ?? '').trim()
    if (!reason || [...reason].length > 500) {
      setValidation(true)
      return
    }
    setValidation(false)
    report.mutate(reason, { onSuccess: onSent })
  }

  return <form className="requester-action-form" onSubmit={submit}>
    <h3>Signaler ce profil</h3>
    <fieldset disabled={report.isPending}>
      <label>Motif du signalement<textarea name="reason" rows={3} required /></label>
      <div className="workspace-actions">
        <button className="workspace-button" type="submit">Confirmer le signalement</button>
        <button className="account-action" type="button" onClick={onCancel}>Annuler</button>
      </div>
    </fieldset>
    {validation && <p role="alert">Le motif doit contenir entre 1 et 500 caractères.</p>}
    {!validation && report.isError && <p role="alert">{apiFailure(report.error, 'Le signalement n’a pas pu être confirmé.')}</p>}
  </form>
}

export default function DonorProfileActions({ api, userId, accountId }: {
  api: BloodlinkApi; userId: number; accountId: number
}) {
  const [action, setAction] = useState<'solicit' | 'report'>()
  const [success, setSuccess] = useState<string>()
  function done(message: string) {
    setAction(undefined)
    setSuccess(message)
  }

  return <>
    {success && <p className="requester-notice" role="status">{success}</p>}
    {!action && <div className="workspace-actions">
      {userId !== accountId && <button className="workspace-button" type="button" onClick={() => {
        setSuccess(undefined)
        setAction('solicit')
      }}><Send size={16} aria-hidden="true" />Envoyer une sollicitation</button>}
      <button className="account-action" type="button" onClick={() => {
        setSuccess(undefined)
        setAction('report')
      }}><Flag size={16} aria-hidden="true" />Signaler le profil</button>
    </div>}
    {action === 'solicit' && <SolicitationForm api={api} userId={userId} onCancel={() => setAction(undefined)}
      onSent={() => done('Sollicitation envoyée.')} />}
    {action === 'report' && <ReportForm api={api} userId={userId} onCancel={() => setAction(undefined)}
      onSent={() => done('Signalement envoyé.')} />}
  </>
}
