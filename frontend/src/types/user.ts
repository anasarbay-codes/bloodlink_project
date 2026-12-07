export type UserMode = 'DONOR' | 'REQUESTER'

export interface Account {
  id: number
  displayName: string
  role: 'USER' | 'ADMIN'
  activeMode: UserMode
  accountStatus: 'ACTIVE' | 'SUSPENDED'
  createdAt: string
}
