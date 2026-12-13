import { X } from 'lucide-react'
import { useId, useLayoutEffect, useRef, type ReactNode } from 'react'
import '../../styles/requester.css'

export default function RequesterDialog({ title, children, onClose, busy = false, wide = false }: {
  title: string; children: ReactNode; onClose: () => void; busy?: boolean; wide?: boolean
}) {
  const dialog = useRef<HTMLDialogElement>(null)
  const titleId = useId()
  useLayoutEffect(() => {
    const element = dialog.current
    if (element && !element.open) element.showModal()
  }, [])

  return <dialog ref={dialog} aria-labelledby={titleId} className={wide ? 'requester-dialog requester-dialog--wide' : 'requester-dialog'} onCancel={event => {
    event.preventDefault()
    if (!busy) onClose()
  }}>
    <h2 id={titleId}>{title}</h2>
    <button className="requester-dialog__close" type="button" aria-label="Fermer" onClick={onClose} disabled={busy}><X size={20} /></button>
    {children}
  </dialog>
}
