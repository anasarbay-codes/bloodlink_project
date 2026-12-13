import { useQuery, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { ShieldCheck } from 'lucide-react'
import { useLayoutEffect, useRef, useState, type FormEvent } from 'react'
import { apiFailure, type BloodlinkApi, type ContactShareWrite } from '../../api/bloodlink'

function OtherContact({ api, id, otherId }: { api: BloodlinkApi; id: number; otherId: number }) {
  const contact = useQuery({
    queryKey: ['requester-contact-share', id], queryFn: ({ signal }) => api.readContactShare(id, signal),
    retry: false, gcTime: 0, refetchOnMount: 'always', refetchOnWindowFocus: 'always', networkMode: 'always',
  })

  if (contact.isFetching || contact.isPending) return <p role="status">Lecture des coordonnées…</p>
  if (contact.isError) {
    const status = isAxiosError(contact.error) ? contact.error.response?.status : undefined
    if (status === 404) return <p>Aucune coordonnée de l’autre participant n’est accessible actuellement.</p>
    return <div className="workspace-actions">
      <p role="alert">{apiFailure(contact.error, 'Impossible de consulter les coordonnées.')}</p>
      <button className="account-action" type="button" onClick={() => void contact.refetch()}>Relire les coordonnées</button>
    </div>
  }
  const { fromUserId, phone, contactEmail } = contact.data
  if (fromUserId !== otherId || (!phone && !contactEmail)) return <p>Aucune coordonnée de l’autre participant n’est accessible actuellement.</p>

  return <div className="workspace-contact requester-contact">
    <strong>Coordonnées partagées par l’autre participant</strong>
    {phone && <a href={`tel:${phone.replace(/[^+\d]/g, '')}`}>{phone}</a>}
    {contactEmail && <a href={`mailto:${encodeURIComponent(contactEmail)}`}>{contactEmail}</a>}
  </div>
}

function contactInput(form: HTMLFormElement): ContactShareWrite | string {
  const values = new FormData(form)
  const phone = String(values.get('phone') ?? '').trim()
  const contactEmail = String(values.get('contactEmail') ?? '').trim()
  if (!values.has('consent')) return 'Cochez la case de consentement pour partager vos coordonnées.'
  if (!phone && !contactEmail) return 'Saisissez un téléphone ou une adresse email.'
  if (phone && (phone.length > 30 || !/^\+?[0-9 .()-]+$/.test(phone) || !/^\d{7,15}$/.test(phone.replace(/\D/g, '')))) {
    return 'Saisissez un numéro de téléphone valide de 7 à 15 chiffres.'
  }
  if (contactEmail && ([...contactEmail].length > 254 || !/^[^\s@<>,;]+@[^\s@<>,;]+\.[^\s@<>,;]+$/.test(contactEmail))) {
    return 'Saisissez une adresse email valide.'
  }
  return { consent: true, phone: phone || undefined, contactEmail: contactEmail || undefined }
}

export default function InteractionContactShare({ api, id, otherId, onPending }: {
  api: BloodlinkApi; id: number; otherId: number; onPending: (pending: boolean) => void
}) {
  const cache = useQueryClient()
  const writing = useRef(false)
  const mounted = useRef(false)
  const [pending, setPending] = useState(false)
  const [reading, setReading] = useState(true)
  const [error, setError] = useState<string>()
  const [success, setSuccess] = useState<string>()
  useLayoutEffect(() => {
    mounted.current = true
    return () => { mounted.current = false }
  }, [])

  function clearRead() {
    setReading(false)
    void cache.cancelQueries({ queryKey: ['requester-contact-share', id] })
    cache.removeQueries({ queryKey: ['requester-contact-share', id] })
  }

  async function write(form: HTMLFormElement, input?: ContactShareWrite) {
    if (writing.current) return
    writing.current = true
    setPending(true)
    onPending(true)
    setError(undefined)
    setSuccess(undefined)
    try {
      if (input) {
        await api.shareContact(id, input)
        if (mounted.current) setSuccess('Vos coordonnées ont été partagées.')
      } else {
        form.reset()
        clearRead()
        await api.withdrawContactShare(id)
        if (mounted.current) setSuccess('Votre partage a été retiré.')
      }
      if (mounted.current) form.reset()
    } catch (failure) {
      if (!mounted.current) return
      const status = isAxiosError(failure) ? failure.response?.status : undefined
      if (status === 401 || status === 403 || status === 404 || status === 409) {
        form.reset()
        clearRead()
      }
      setError(apiFailure(failure, 'La modification du partage n’a pas pu être confirmée.'))
    } finally {
      writing.current = false
      if (mounted.current) {
        setPending(false)
        onPending(false)
      }
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (writing.current) return
    const input = contactInput(event.currentTarget)
    if (typeof input === 'string') {
      setSuccess(undefined)
      setError(input)
      return
    }
    void write(event.currentTarget, input)
  }

  return <section className="requester-detail" aria-label="Partage des coordonnées">
    <h3 className="workspace-icon-text"><ShieldCheck size={19} aria-hidden="true" />Partage des coordonnées</h3>
    {reading ? <OtherContact api={api} id={id} otherId={otherId} />
      : <button className="account-action" type="button" disabled={pending}
        onClick={() => setReading(true)}>Consulter les coordonnées</button>}
    <form className="requester-action-form" onSubmit={submit}>
      <fieldset disabled={pending}>
        <label>Téléphone à partager<input name="phone" type="tel" autoComplete="off" /></label>
        <label>Email à partager<input name="contactEmail" inputMode="email" autoComplete="off" /></label>
        <label className="workspace-check"><input name="consent" type="checkbox" />
          Je consens à partager ces coordonnées avec l’autre participant
        </label>
        <div className="workspace-actions">
          <button className="workspace-button" type="submit">Partager mes coordonnées</button>
          <button className="account-action" type="button" onClick={event => {
            if (event.currentTarget.form) void write(event.currentTarget.form)
          }}>Retirer mon partage</button>
        </div>
      </fieldset>
    </form>
    {pending && <p role="status">Modification du partage…</p>}
    {error && <p role="alert">{error}</p>}
    {success && <p className="requester-notice" role="status">{success}</p>}
  </section>
}
