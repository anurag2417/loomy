import type { User } from 'firebase/auth'

export type ProductResponse = {
  id: number
  productName: string
  description: string
  categoryTags: string[]
  sellerProfileId: number
}

const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '')

export async function loadProducts(user: User): Promise<ProductResponse[]> {
  const token = await user.getIdToken()
  const response = await fetch(`${apiBaseUrl}/api/listings`, {
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/json',
    },
  })

  if (!response.ok) {
    if (response.status === 401) {
      throw new Error('Your sign-in could not be verified by the marketplace API.')
    }
    throw new Error(`Could not load listings (${response.status}).`)
  }

  return response.json() as Promise<ProductResponse[]>
}
