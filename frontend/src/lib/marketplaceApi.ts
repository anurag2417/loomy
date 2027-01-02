import type { User } from 'firebase/auth'

export type ProductResponse = {
  id: number
  productName: string
  description: string
  categoryTags: string[]
  sellerProfileId: number
}

type ProductPageResponse = {
  content: ProductResponse[]
  page: number
  last: boolean
}

const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '')

export async function loadProducts(user: User | null): Promise<ProductResponse[]> {
  const token = user ? await user.getIdToken() : null
  const products: ProductResponse[] = []
  let page = 0

  while (true) {
    const response = await fetch(`${apiBaseUrl}/api/listings?page=${page}&size=100`, {
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        Accept: 'application/json',
      },
    })

    if (!response.ok) {
      if (response.status === 401) {
        throw new Error('Your sign-in could not be verified by the marketplace API.')
      }
      throw new Error(`Could not load listings (${response.status}).`)
    }

    const result = await response.json() as ProductPageResponse
    if (!Array.isArray(result.content) || result.page !== page || typeof result.last !== 'boolean') {
      throw new Error('The marketplace API returned an invalid listings page.')
    }
    products.push(...result.content)

    if (result.last) {
      return products
    }
    if (result.content.length === 0) {
      throw new Error('The marketplace API returned an empty page before the last page.')
    }
    page += 1
  }
}
