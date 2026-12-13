import type { InteractionStatus, RequestStatus } from '../../api/bloodlink'

const labels = {
  OPEN: 'Ouverte', CLOSED: 'Clôturée', CANCELLED: 'Annulée',
  PENDING: 'En attente', ACCEPTED: 'Acceptée', REJECTED: 'Refusée',
} satisfies Record<RequestStatus | InteractionStatus, string>

export default function RequesterStatus({ value }: { value: RequestStatus | InteractionStatus }) {
  return <span className={`requester-status requester-status--${value.toLowerCase()}`}>{labels[value]}</span>
}
