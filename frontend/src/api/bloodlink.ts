import { isAxiosError, type AxiosInstance } from 'axios'

export const bloodGroups = {
  A_POS: 'A+', A_NEG: 'A−', B_POS: 'B+', B_NEG: 'B−', AB_POS: 'AB+', AB_NEG: 'AB−', O_POS: 'O+', O_NEG: 'O−',
} as const

export type BloodType = keyof typeof bloodGroups
export type Urgency = 'NORMAL' | 'URGENT'
export type InteractionStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'CANCELLED'
export type ReportStatus = 'PENDING' | 'RESOLVED' | 'DISMISSED'
export type TargetType = 'DONOR_PROFILE' | 'BLOOD_REQUEST' | 'USER'
export type AccountStatus = 'ACTIVE' | 'SUSPENDED'
export type Page<T> = { items: T[]; page: number; size: number; totalElements: number; totalPages: number }

export type DonorWrite = {
  bloodType: BloodType; city: string; available: boolean; shareContact: boolean
  phone: string | null; contactEmail: string | null; lastDonationDate: string | null
}
export type DonorProfile = DonorWrite & {
  userId: number; published: boolean; moderatedHidden: boolean; createdAt: string; updatedAt: string
}
export type BloodRequest = {
  id: number; requesterId: number; requesterDisplayName: string; title: string; bloodType: BloodType
  city: string; urgencyLevel: Urgency; description: string | null; collectionCenter: string | null
  createdAt: string; phone?: string; contactEmail?: string
}
export type Interaction = {
  id: number; senderId: number; receiverId: number; senderDisplayName: string; receiverDisplayName: string
  bloodRequestId: number | null; type: 'SOLICITATION' | 'OFFER'; status: InteractionStatus
  message: string | null; createdAt: string
}
export type Report = {
  id: number; targetType: TargetType; targetId: number; reason: string; status: ReportStatus; createdAt: string
}
export type ReportTarget = {
  id: number; type: TargetType; displayName?: string; bloodType?: BloodType; city?: string; status?: string
  moderatedHidden?: boolean; accountStatus?: AccountStatus; role?: 'USER' | 'ADMIN'
}

export function createBloodlinkApi(client: AxiosInstance, signal: AbortSignal) {
  async function get<T>(path: string, params?: object) {
    return (await client.get<T>(path, { signal, params })).data
  }
  async function send<T>(method: 'put' | 'patch' | 'post', path: string, data: object) {
    return (await client.request<T>({ method, url: path, data, signal })).data
  }
  return {
    async donorProfile() {
      try {
        return await get<DonorProfile>('/donors/me')
      } catch (error) {
        if (apiErrorCode(error) === 'DONOR_PROFILE_NOT_FOUND') return null
        throw error
      }
    },
    saveDonor: (profile: DonorWrite) => send<DonorProfile>('put', '/donors/me', profile),
    donorAvailability: (available: boolean) => send<DonorProfile>('patch', '/donors/me/availability', { available }),
    donorVisibility: (published: boolean) => send<DonorProfile>('patch', '/donors/me/visibility', { published }),
    bloodRequests: (filters: { page?: number; size?: number; bloodType?: BloodType; city?: string; urgencyLevel?: Urgency }) =>
      get<Page<BloodRequest>>('/requests', filters),
    interactions: (direction: 'received' | 'sent', page = 0, size = 20) =>
      get<Page<Interaction>>('/interactions', { direction, page, size }),
    sendOffer: (bloodRequestId: number) => send<Interaction>('post', '/interactions', { type: 'OFFER', bloodRequestId }),
    changeInteraction: (id: number, status: Exclude<InteractionStatus, 'PENDING'>) =>
      send<Interaction>('patch', `/interactions/${id}/status`, { status }),
    report: (targetType: TargetType, targetId: number, reason: string) =>
      send<Report>('post', '/reports', { targetType, targetId, reason }),
    reports: (status: ReportStatus | undefined, page: number) => get<Page<Report>>('/admin/reports', { status, page }),
    reportTarget: (id: number) => get<ReportTarget>(`/admin/reports/${id}/target`),
    resolveReport: (id: number, status: Exclude<ReportStatus, 'PENDING'>) =>
      send<Report>('patch', `/admin/reports/${id}/status`, { status }),
    moderateVisibility: (type: 'DONOR_PROFILE' | 'BLOOD_REQUEST', id: number, moderatedHidden: boolean) =>
      send('patch', `/admin/${type === 'DONOR_PROFILE' ? 'donors' : 'requests'}/${id}/visibility`, { moderatedHidden }),
    moderateAccount: (id: number, accountStatus: AccountStatus) =>
      send('patch', `/admin/users/${id}/status`, { accountStatus }),
  }
}

export type BloodlinkApi = ReturnType<typeof createBloodlinkApi>

function apiErrorCode(error: unknown) {
  return isAxiosError<{ code?: string }>(error) ? error.response?.data?.code : undefined
}

export function apiFailure(error: unknown, fallback: string) {
  const code = apiErrorCode(error)
  switch (code) {
    case 'DUPLICATE_INTERACTION': return 'Une proposition est déjà en attente pour cette demande.'
    case 'INTERACTION_NOT_ALLOWED': return 'Cette action est indisponible pour cette interaction.'
    case 'INVALID_TRANSITION': return 'L’état a changé. Actualisez la liste avant de réessayer.'
    case 'VALIDATION_ERROR': return 'Vérifiez les informations saisies.'
    case 'ACCOUNT_SUSPENDED': return 'Votre compte est suspendu.'
    case 'FORBIDDEN': return 'Vous n’avez pas accès à cette action.'
    case 'NOT_FOUND': return 'Cette ressource est introuvable ou inaccessible.'
    default: return fallback
  }
}

export const profileKey = ['donor-profile'] as const
