import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { Megaphone, Plus, Save, ShieldCheck } from 'lucide-react'
import { bloodGroups, type BloodType, type RequestWrite } from '../../api/bloodlink'
import { BloodOptions } from '../../components/common/WorkspaceUi'

export default function RequestForm({ initial, pending, error, onSubmit, onCancel }: {
  initial?: RequestWrite
  pending: boolean
  error?: string
  onSubmit: (request: RequestWrite) => void
  onCancel?: () => void
}) {
  const [validation, setValidation] = useState<string>()

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending) return
    const form = new FormData(event.currentTarget)
    const value = (name: string) => String(form.get(name) ?? '').trim()
    const title = value('title')
    const bloodType = value('bloodType')
    const city = value('city')
    const urgencyLevel = value('urgencyLevel')
    const description = value('description')
    const collectionCenter = value('collectionCenter')
    const phone = value('phone')
    const contactEmail = value('contactEmail')
    const shareContact = form.has('shareContact')

    if (!title || !city || !Object.hasOwn(bloodGroups, bloodType) || (urgencyLevel !== 'NORMAL' && urgencyLevel !== 'URGENT')) {
      setValidation('Renseignez le titre, le groupe sanguin, la ville et le niveau d’urgence.')
      return
    }
    const limits = [
      { text: title, max: 120, label: 'Le titre' },
      { text: city, max: 100, label: 'La ville' },
      { text: description, max: 2000, label: 'La description' },
      { text: collectionCenter, max: 150, label: 'Le centre de collecte' },
      { text: phone, max: 30, label: 'Le téléphone' },
      { text: contactEmail, max: 254, label: 'L’adresse email' },
    ]
    const tooLong = limits.find(field => [...field.text].length > field.max)
    if (tooLong) {
      setValidation(`${tooLong.label} doit contenir au maximum ${tooLong.max} caractères.`)
      return
    }
    if (phone && (!/^\+?[0-9 .()-]+$/.test(phone) || !/^\d{7,15}$/.test(phone.replace(/\D/g, '')))) {
      setValidation('Saisissez un numéro de téléphone valide de 7 à 15 chiffres.')
      return
    }
    if (contactEmail && !/^[^\s@<>,;]+@[^\s@<>,;]+\.[^\s@<>,;]+$/.test(contactEmail)) {
      setValidation('Saisissez une adresse email valide.')
      return
    }
    if (shareContact && !phone && !contactEmail) {
      setValidation('Ajoutez un téléphone ou une adresse email pour partager vos coordonnées.')
      return
    }
    setValidation(undefined)
    onSubmit({ title, bloodType: bloodType as BloodType, city, urgencyLevel, description: description || null,
      collectionCenter: collectionCenter || null, phone: phone || null, contactEmail: contactEmail || null, shareContact })
  }

  return <form className="workspace-card requester-request-form" onSubmit={submit}>
    <div className="requester-form-heading">
      <span className="requester-interaction-icon"><Megaphone size={21} aria-hidden="true" /></span>
      <div><h2>{initial ? 'Modifier mon annonce' : 'Votre demande de sang'}</h2>
        <p>Renseignez le titre, le groupe sanguin et la ville.</p></div>
    </div>
    <fieldset className="workspace-fields requester-form-fields" disabled={pending}>
      <label className="requester-field--wide">Titre de l’annonce<input name="title" defaultValue={initial?.title}
        placeholder="Ex. Recherche de donneurs O+ à Rabat" required /></label>
      <label>Groupe sanguin<select name="bloodType" defaultValue={initial?.bloodType ?? ''} required>
        <option value="" disabled>Choisir un groupe</option><BloodOptions />
      </select></label>
      <label>Ville<input name="city" defaultValue={initial?.city} placeholder="Ex. Rabat" required /></label>
      <label>Niveau d’urgence<select name="urgencyLevel" defaultValue={initial?.urgencyLevel ?? 'NORMAL'} required>
        <option value="NORMAL">Non urgente</option><option value="URGENT">Urgente</option>
      </select></label>
      <label>Centre de collecte (facultatif)<input name="collectionCenter" defaultValue={initial?.collectionCenter ?? ''} /></label>
      <label className="requester-field--wide">Description (facultative)<textarea name="description" defaultValue={initial?.description ?? ''}
        placeholder="Indiquez les informations pratiques pour les donneurs." rows={4} /></label>
      <div className="requester-form-heading requester-field--wide requester-form-contact">
        <span className="requester-interaction-icon"><ShieldCheck size={21} aria-hidden="true" /></span>
        <div><h3>Vos coordonnées</h3><p>Vous choisissez si elles sont partagées sur cette annonce.</p></div>
      </div>
      <label>Téléphone (facultatif)<input name="phone" type="tel" defaultValue={initial?.phone ?? ''} /></label>
      <label>Email (facultatif)<input name="contactEmail" inputMode="email" defaultValue={initial?.contactEmail ?? ''} /></label>
      <label className="workspace-check requester-consent">
        <input name="shareContact" type="checkbox" defaultChecked={initial?.shareContact ?? false} />
        Autoriser le partage de mes coordonnées sur cette annonce
      </label>
      <div className="workspace-actions requester-form-actions">
        {onCancel
          ? <button className="account-action" type="button" onClick={onCancel}>Abandonner la modification</button>
          : !pending && <Link className="account-action" to="/account/requester/annonces">Annuler</Link>}
        <button className="workspace-button" type="submit">
          {initial ? <Save size={16} aria-hidden="true" /> : <Plus size={17} aria-hidden="true" />}
          {initial ? 'Enregistrer les modifications' : 'Publier mon annonce'}
        </button>
      </div>
    </fieldset>
    {pending && <p role="status">Enregistrement…</p>}
    {(validation || error) && <p className="requester-form-error" role="alert">{validation || error}</p>}
  </form>
}
