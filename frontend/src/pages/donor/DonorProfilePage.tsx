import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { apiFailure, profileKey, type BloodType, type BloodlinkApi, type DonorWrite } from '../../api/bloodlink'
import { BloodOptions, PageHeading } from '../../components/common/WorkspaceUi'

export default function DonorProfilePage({ api }: { api: BloodlinkApi }) {
  const cache = useQueryClient()
  const profile = useQuery({ queryKey: profileKey, queryFn: api.donorProfile, retry: false })
  const save = useMutation({ mutationFn: api.saveDonor, onSuccess: value => cache.setQueryData(profileKey, value) })
  const visibility = useMutation({ mutationFn: api.donorVisibility, onSuccess: value => cache.setQueryData(profileKey, value) })
  const value = profile.data

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const payload: DonorWrite = {
      bloodType: data.get('bloodType') as BloodType, city: String(data.get('city')).trim(),
      phone: String(data.get('phone')).trim() || null, contactEmail: String(data.get('contactEmail')).trim() || null,
      lastDonationDate: String(data.get('lastDonationDate')) || null,
      available: data.get('available') === 'yes', shareContact: data.has('shareContact'),
    }
    visibility.reset()
    save.mutate(payload)
  }

  return <>
    <PageHeading title="Mon profil donneur">Gérez votre disponibilité, votre visibilité et vos coordonnées.</PageHeading>
    {profile.isPending && <p role="status">Chargement du profil…</p>}
    {profile.isError && <div className="workspace-card">
      <p role="alert">Impossible de charger votre profil.</p>
      <button className="account-action" type="button" onClick={() => void profile.refetch()}>Réessayer</button>
    </div>}
    {value !== undefined && <>
      <form className="workspace-card" key={`${value?.userId ?? 'new'}-${value?.updatedAt ?? ''}`} onSubmit={submit}>
        <h2>{value ? 'Informations du profil' : 'Créer mon profil'}</h2>
        {!value && <p>La création publie votre profil. Il apparaît dans l’annuaire si vous choisissez d’être disponible.</p>}
        <fieldset className="workspace-fields" disabled={save.isPending || visibility.isPending}>
          <label>Groupe sanguin déclaré<select name="bloodType" defaultValue={value?.bloodType ?? ''} required>
            <option value="" disabled>Sélectionner un groupe</option><BloodOptions />
          </select></label>
          <label>Ville<input name="city" defaultValue={value?.city} maxLength={100} required /></label>
          <label>Disponibilité<select name="available" defaultValue={value ? (value.available ? 'yes' : 'no') : ''} required>
            <option value="" disabled>Sélectionner</option><option value="yes">Disponible</option><option value="no">Indisponible</option>
          </select></label>
          <label>Dernier don (facultatif)<input name="lastDonationDate" type="date" defaultValue={value?.lastDonationDate ?? ''}
            max={new Date().toISOString().slice(0, 10)} /></label>
          <label>Téléphone (facultatif)<input name="phone" type="tel" maxLength={30} defaultValue={value?.phone ?? ''} /></label>
          <label>Email de contact (facultatif)<input name="contactEmail" type="email" maxLength={254} defaultValue={value?.contactEmail ?? ''} /></label>
          <label className="workspace-check"><input name="shareContact" type="checkbox" defaultChecked={value?.shareContact} />
            Partager mes coordonnées sur mon profil visible</label>
          <div className="workspace-actions"><button className="workspace-button" type="submit">
            {save.isPending ? 'Enregistrement…' : value ? 'Enregistrer' : 'Créer mon profil'}
          </button></div>
        </fieldset>
      </form>
      {value && <section className="workspace-card">
        <h2>Visibilité dans l’annuaire</h2>
        <p>{value.moderatedHidden ? 'Profil masqué par la modération.' : value.published ? 'Profil publié.' : 'Profil masqué.'}
          {value.published && !value.available && ' Votre indisponibilité le retire de l’annuaire.'}</p>
        <div className="workspace-actions"><button className="account-action" type="button" disabled={visibility.isPending || save.isPending}
          onClick={() => { save.reset(); visibility.mutate(!value.published) }}>
          {value.published ? 'Masquer mon profil' : 'Publier mon profil'}</button></div>
      </section>}
    </>}
    {(save.isError || visibility.isError) && <p role="alert">{apiFailure(save.error ?? visibility.error, 'La modification n’a pas été enregistrée.')}</p>}
    {(save.isSuccess || visibility.isSuccess) && <p role="status">Profil mis à jour.</p>}
  </>
}
