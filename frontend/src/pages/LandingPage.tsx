import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { motion, useReducedMotion } from 'framer-motion'
import {
  createUserWithEmailAndPassword,
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signOut,
  type User,
} from 'firebase/auth'
import { AspectRatio } from '@astryxdesign/core/AspectRatio'
import { AppShell } from '@astryxdesign/core/AppShell'
import { Button } from '@astryxdesign/core/Button'
import { Card } from '@astryxdesign/core/Card'
import { Dialog, DialogHeader } from '@astryxdesign/core/Dialog'
import { Grid } from '@astryxdesign/core/Grid'
import { HStack } from '@astryxdesign/core/HStack'
import { Heading, Text } from '@astryxdesign/core/Text'
import { Icon } from '@astryxdesign/core/Icon'
import { Layout, LayoutContent } from '@astryxdesign/core/Layout'
import { Section } from '@astryxdesign/core/Section'
import { TextInput } from '@astryxdesign/core/TextInput'
import { TopNav } from '@astryxdesign/core/TopNav'
import { VStack } from '@astryxdesign/core/VStack'
import { ArrowRightIcon, SparklesIcon } from '@heroicons/react/20/solid'
import { firebaseAuth, isFirebaseConfigured } from '../lib/firebase'
import { loadProducts, type ProductResponse } from '../lib/marketplaceApi'

type AuthMode = 'signin' | 'signup'
type LocalUser = { email: string; isLocal: true }
type ProductCardData = {
  id: string
  name: string
  maker: string
  category: string
  image: string
  description: string
}

const localAuthEnabled = import.meta.env.DEV && import.meta.env.VITE_LOCAL_AUTH_ENABLED === 'true'
const localTestEmail = 'maker@loomy.local'
const localTestPassword = 'loomy-local-2027'

function isLocalUser(user: User | LocalUser): user is LocalUser {
  return 'isLocal' in user
}

const inspirationProducts: ProductCardData[] = [
  {
    id: 'mug',
    name: 'Glazed tea mug',
    maker: 'Clay Studio',
    category: 'Ceramics',
    image:
      'https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?auto=format&fit=crop&w=1100&q=85',
    description: 'A slow morning, made a little more special.',
  },
  {
    id: 'linen',
    name: 'Everyday linen tote',
    maker: 'Morrow & Thread',
    category: 'Textiles',
    image:
      'https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=1100&q=85',
    description: 'Cut and stitched in small batches.',
  },
  {
    id: 'vase',
    name: 'Sunday wildflower vase',
    maker: 'Moss & Kiln',
    category: 'Home',
    image:
      'https://images.unsplash.com/photo-1578500494198-246f612d3b3d?auto=format&fit=crop&w=1100&q=85',
    description: 'Made for whatever is blooming nearby.',
  },
  {
    id: 'print',
    name: 'Little garden print',
    maker: 'Fern House Press',
    category: 'Prints',
    image:
      'https://images.unsplash.com/photo-1577083552431-6e5fd01aa342?auto=format&fit=crop&w=1100&q=85',
    description: 'A tiny reminder to look a little closer.',
  },
]

const categories = ['All finds', 'Ceramics', 'Textiles', 'Home', 'Prints']

function mapProduct(product: ProductResponse, index: number): ProductCardData {
  const inspiration = inspirationProducts[index % inspirationProducts.length]
  return {
    id: String(product.id),
    name: product.productName,
    maker: `Independent maker ${product.sellerProfileId}`,
    category: product.categoryTags[0] ?? 'Handmade',
    image: inspiration.image,
    description: product.description,
  }
}

function reveal(reducedMotion: boolean) {
  return {
    initial: reducedMotion ? false : { opacity: 0, y: 22 },
    whileInView: { opacity: 1, y: 0 },
    viewport: { once: true, amount: 0.18 },
    transition: { duration: 0.65, ease: [0.22, 1, 0.36, 1] as const },
  }
}

export default function LandingPage() {
  const reducedMotion = useReducedMotion() ?? false
  const [user, setUser] = useState<User | LocalUser | null>(() => {
    if (localAuthEnabled && sessionStorage.getItem('loomy-local-user') === 'true') {
      return { email: localTestEmail, isLocal: true }
    }
    return null
  })
  const [authReady, setAuthReady] = useState(localAuthEnabled || !firebaseAuth)
  const [authOpen, setAuthOpen] = useState(false)
  const [authMode, setAuthMode] = useState<AuthMode>('signin')
  const [email, setEmail] = useState(localAuthEnabled ? localTestEmail : '')
  const [password, setPassword] = useState(localAuthEnabled ? localTestPassword : '')
  const [authError, setAuthError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [products, setProducts] = useState<ProductResponse[]>([])
  const [catalogError, setCatalogError] = useState('')
  const [isLoadingCatalog, setIsLoadingCatalog] = useState(false)
  const [activeCategory, setActiveCategory] = useState('All finds')

  useEffect(() => {
    if (localAuthEnabled || !firebaseAuth) return

    return onAuthStateChanged(
      firebaseAuth,
      (currentUser) => {
        setUser(currentUser)
        setAuthReady(true)
      },
      (error) => {
        setAuthError(error.message)
        setAuthReady(true)
      },
    )
  }, [])

  useEffect(() => {
    if (!user) {
      setProducts([])
      setCatalogError('')
      return
    }

    let isCurrent = true
    setIsLoadingCatalog(true)
    void loadProducts(isLocalUser(user) ? null : user)
      .then((loadedProducts) => {
        if (isCurrent) {
          setProducts(loadedProducts)
          setCatalogError('')
        }
      })
      .catch((error: unknown) => {
        if (isCurrent) {
          setCatalogError(error instanceof Error ? error.message : 'Could not load your catalog.')
        }
      })
      .finally(() => {
        if (isCurrent) {
          setIsLoadingCatalog(false)
        }
      })

    return () => {
      isCurrent = false
    }
  }, [user])

  const visibleProducts = useMemo(() => {
    const catalogProducts = products.map(mapProduct)
    const source = catalogProducts.length > 0 ? catalogProducts : inspirationProducts
    if (activeCategory === 'All finds') return source
    return source.filter((product) => product.category.toLowerCase() === activeCategory.toLowerCase())
  }, [activeCategory, products])

  const openAuth = (mode: AuthMode) => {
    setAuthMode(localAuthEnabled ? 'signin' : mode)
    setAuthError('')
    setAuthOpen(true)
  }

  const handleAuthSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setAuthError('')
    if (localAuthEnabled) {
      if (email.trim().toLowerCase() !== localTestEmail || password !== localTestPassword) {
        setAuthError('Use the temporary local account shown below.')
        return
      }
      sessionStorage.setItem('loomy-local-user', 'true')
      setUser({ email: localTestEmail, isLocal: true })
      setPassword('')
      setAuthOpen(false)
      return
    }
    if (!firebaseAuth || !isFirebaseConfigured) {
      setAuthError('Add your Firebase web app settings to frontend/.env.local to enable sign-in.')
      return
    }

    setIsSubmitting(true)
    try {
      if (authMode === 'signup') {
        await createUserWithEmailAndPassword(firebaseAuth, email.trim(), password)
      } else {
        await signInWithEmailAndPassword(firebaseAuth, email.trim(), password)
      }
      setPassword('')
      setAuthOpen(false)
    } catch (error: unknown) {
      setAuthError(error instanceof Error ? error.message : 'Authentication could not be completed.')
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleSignOut = async () => {
    if (user && isLocalUser(user)) {
      sessionStorage.removeItem('loomy-local-user')
      setUser(null)
      return
    }
    if (!firebaseAuth) return
    await signOut(firebaseAuth)
  }

  const featuredProducts = visibleProducts.length ? visibleProducts : []
  const heroPhoto =
    'https://images.unsplash.com/photo-1494438639946-1ebd1d20bf85?auto=format&fit=crop&w=2200&q=90'

  return (
    <AppShell
      height="auto"
      contentPadding={0}
      variant="wash"
      topNav={
        <TopNav
          label="Loomy marketplace navigation"
          heading={
            <HStack gap={1} vAlign="center">
              <Icon icon={SparklesIcon} color="orange" size="md" />
              <Text weight="bold">loomy</Text>
            </HStack>
          }
          centerContent={
            <HStack gap={1} wrap="wrap" vAlign="center">
              <Button label="Discover" variant="ghost" href="#collection" />
              <Button label="Our makers" variant="ghost" href="#makers" />
              <Button label="Our story" variant="ghost" href="#story" />
            </HStack>
          }
          endContent={
            user ? (
              <HStack gap={2} vAlign="center">
                <Text color="secondary">{user.email ?? 'Maker account'}</Text>
                <Button label="Sign out" variant="secondary" onClick={handleSignOut} />
              </HStack>
            ) : (
              <Button
                label={authReady ? 'Sign in' : 'Loading'}
                variant="secondary"
                isDisabled={!authReady}
                onClick={() => openAuth('signin')}
              />
            )
          }
        />
      }
    >
      <Layout
        height="auto"
        content={
          <LayoutContent role="region" label="Marketplace home" padding={6}>
            <VStack id="top" gap={10}>
              <VStack gap={6} hAlign="center">
                <VStack gap={3} hAlign="center" maxWidth="48rem">
                  <Text type="label" color="accent" weight="semibold">
                    GOOD THINGS, MADE BY HAND
                  </Text>
                  <Heading
                    level={1}
                    type="display-1"
                    justify="center"
                    textWrap="balance"
                  >
                    Find the feeling in handmade.
                  </Heading>
                  <Text type="large" color="secondary" justify="center" textWrap="balance">
                    Meet the independent makers behind the pieces you’ll keep, gift, and pass down.
                  </Text>
                </VStack>
                <HStack gap={2} wrap="wrap" hAlign="center">
                  <Button
                    label="Explore the collection"
                    variant="primary"
                    size="lg"
                    href="#collection"
                    endContent={<Icon icon={ArrowRightIcon} size="sm" color="inherit" />}
                  />
                  <Button
                    label="Open your shop"
                    variant="secondary"
                    size="lg"
                    onClick={() => openAuth('signup')}
                  />
                </HStack>
              </VStack>

              <motion.section {...reveal(reducedMotion)}>
                <Section variant="transparent" padding={0}>
                  <VStack gap={2}>
                    <AspectRatio ratio={16 / 9} fit="cover">
                      <motion.img
                        src={heroPhoto}
                        alt="Sunlit shelves displaying handmade pottery and small-batch home goods"
                        initial={reducedMotion ? false : { scale: 1.08 }}
                        animate={{ scale: 1 }}
                        transition={{ duration: 1.2, ease: 'easeOut' }}
                      />
                    </AspectRatio>
                    <Text type="supporting" color="secondary">
                      Small-batch finds. Big-hearted makers.
                    </Text>
                  </VStack>
                </Section>
              </motion.section>

              <Section variant="transparent" padding={0}>
                <VStack as="section" id="collection" gap={4}>
                  <VStack gap={4}>
                    <HStack hAlign="between" vAlign="end" wrap="wrap" gap={3}>
                      <VStack gap={1}>
                        <Text type="label" color="accent" weight="semibold">
                          A LITTLE SOMETHING SPECIAL
                        </Text>
                        <Heading level={2} type="display-3">
                          Finds with a story
                        </Heading>
                      </VStack>
                      {user && (
                        <Text color="secondary">
                          {isLoadingCatalog
                            ? 'Finding your latest listings…'
                            : products.length
                              ? `${products.length} listing${products.length === 1 ? '' : 's'} in your catalog`
                              : 'Your catalog is ready for its first listing.'}
                        </Text>
                      )}
                    </HStack>

                    <HStack gap={1} wrap="wrap">
                      {categories.map((category) => (
                        <Button
                          key={category}
                          label={category}
                          variant={activeCategory === category ? 'primary' : 'ghost'}
                          size="sm"
                          onClick={() => setActiveCategory(category)}
                        />
                      ))}
                    </HStack>

                    {catalogError && (
                      <Card variant="red" padding={3}>
                        <Text>{catalogError}</Text>
                      </Card>
                    )}

                    {featuredProducts.length ? (
                      <Grid columns={{ minWidth: 250, max: 4, repeat: 'fill' }} gap={4}>
                        {featuredProducts.map((product, index) => (
                          <motion.article
                            key={product.id}
                            {...reveal(reducedMotion)}
                            transition={{
                              duration: 0.55,
                              delay: reducedMotion ? 0 : (index % 4) * 0.08,
                              ease: [0.22, 1, 0.36, 1],
                            }}
                            whileHover={reducedMotion ? undefined : { y: -7 }}
                          >
                            <Card padding={0} elevation="low">
                              <VStack gap={0}>
                                <AspectRatio ratio={4 / 3} fit="cover">
                                  <img
                                    src={product.image}
                                    alt={`${product.name}, handmade by ${product.maker}`}
                                    loading="lazy"
                                  />
                                </AspectRatio>
                                <VStack gap={1} padding={4}>
                                  <Text type="label" color="accent" weight="semibold">
                                    {product.category}
                                  </Text>
                                  <Heading level={3} weight="semibold">
                                    {product.name}
                                  </Heading>
                                  <Text color="secondary">{product.description}</Text>
                                  <Text type="supporting" color="secondary">
                                    Made by {product.maker}
                                  </Text>
                                </VStack>
                              </VStack>
                            </Card>
                          </motion.article>
                        ))}
                      </Grid>
                    ) : (
                      <Card variant="muted" padding={5}>
                        <Text color="secondary">No finds in this category just yet. Try another one.</Text>
                      </Card>
                    )}
                    {!user && (
                      <Text type="supporting" color="secondary">
                        Sign in to connect your account and load live listings from your marketplace catalog.
                      </Text>
                    )}
                  </VStack>
                </VStack>
              </Section>

              <motion.section {...reveal(reducedMotion)} id="makers">
                <Section variant="muted" padding={6}>
                  <Grid columns={{ minWidth: 280, max: 2, repeat: 'fill' }} gap={6} align="center">
                    <VStack gap={3}>
                      <Text type="label" color="accent" weight="semibold">
                        MADE BY PEOPLE, NOT PRODUCTION LINES
                      </Text>
                      <Heading level={2} type="display-3">
                        The hands behind the handmade.
                      </Heading>
                      <Text color="secondary">
                        Every listing begins with a person, a practice, and a reason to make. Find the maker
                        whose work feels like it belongs in your life.
                      </Text>
                      <Button
                        label="Meet the makers"
                        variant="secondary"
                        href="#collection"
                        endContent={<Icon icon={ArrowRightIcon} size="sm" color="inherit" />}
                      />
                    </VStack>
                    <AspectRatio ratio={4 / 3} fit="cover">
                      <img
                        src="https://images.unsplash.com/photo-1565193566173-7a0ee3dbe261?auto=format&fit=crop&w=1200&q=85"
                        alt="A ceramic artist shaping a piece by hand"
                        loading="lazy"
                      />
                    </AspectRatio>
                  </Grid>
                </Section>
              </motion.section>

              <motion.section {...reveal(reducedMotion)} id="story">
                <Section variant="transparent" padding={0}>
                  <VStack gap={4} hAlign="center" maxWidth="48rem">
                    <Text type="label" color="accent" weight="semibold">
                      MAKE ROOM FOR MEANING
                    </Text>
                    <Heading level={2} type="display-3" justify="center" textWrap="balance">
                      Less scrolling. More “this is so me.”
                    </Heading>
                    <Text color="secondary" justify="center" textWrap="balance">
                      Loomy brings thoughtful shoppers and independent makers a little closer—one useful,
                      beautiful, made-with-care thing at a time.
                    </Text>
                    <Button
                      label="Find your next favorite"
                      variant="primary"
                      href="#collection"
                      endContent={<Icon icon={ArrowRightIcon} size="sm" color="inherit" />}
                    />
                  </VStack>
                </Section>
              </motion.section>

              <Section variant="transparent" padding={0} dividers={['top']}>
                <HStack hAlign="between" wrap="wrap" gap={3}>
                  <HStack gap={1} vAlign="center">
                    <Icon icon={SparklesIcon} color="orange" size="sm" />
                    <Text weight="semibold">loomy</Text>
                  </HStack>
                  <Text type="supporting" color="secondary">
                    Made with care. Found by you.
                  </Text>
                  <Button label="Back to top" variant="ghost" href="#top" />
                </HStack>
              </Section>
            </VStack>
          </LayoutContent>
        }
      />

      <Dialog isOpen={authOpen} onOpenChange={setAuthOpen} purpose="form" padding={4}>
        <VStack gap={4}>
          <DialogHeader
            title={authMode === 'signin' ? 'Welcome back' : 'Make a little room for your work'}
            subtitle={
              authMode === 'signin'
                ? 'Sign in to find your listings and keep your maker shop close.'
                : 'Create your maker account and start building your shop.'
            }
            onOpenChange={setAuthOpen}
          />
          <form onSubmit={handleAuthSubmit}>
            <VStack gap={3}>
              <TextInput
                label="Email address"
                type="email"
                value={email}
                onChange={setEmail}
                autoComplete="email"
                isRequired
              />
              <TextInput
                label="Password"
                type="password"
                value={password}
                onChange={setPassword}
                autoComplete={authMode === 'signin' ? 'current-password' : 'new-password'}
                isRequired
              />
              {authError && (
                <Card variant="red" padding={3}>
                  <Text>{authError}</Text>
                </Card>
              )}
              <Button
                label={authMode === 'signin' ? 'Sign in' : 'Create account'}
                variant="primary"
                type="submit"
                isLoading={isSubmitting}
              />
              {!localAuthEnabled && (
                <Button
                  label={authMode === 'signin' ? 'New to Loomy? Create an account' : 'Already have an account? Sign in'}
                  variant="ghost"
                  onClick={() => {
                    setAuthMode(authMode === 'signin' ? 'signup' : 'signin')
                    setAuthError('')
                  }}
                />
              )}
              {localAuthEnabled && (
                <Text type="supporting" color="secondary" justify="center">
                  Local test account: {localTestEmail} / {localTestPassword}
                </Text>
              )}
              <Text type="supporting" color="secondary" justify="center">
                Google sign-in is planned for a later step.
              </Text>
            </VStack>
          </form>
        </VStack>
      </Dialog>
    </AppShell>
  )
}
