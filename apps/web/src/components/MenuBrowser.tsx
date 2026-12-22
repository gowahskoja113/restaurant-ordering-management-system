import type { Category, Food, Page } from '@restaurant/shared'
import { useInfiniteQuery, useQuery } from '@tanstack/react-query'
import { Plus, Search } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { api } from '../lib/api.ts'
import { formatMoney } from '../lib/format.ts'
import { useDebounced } from '../lib/useDebounced.ts'
import { useCartStore } from '../stores/cart.ts'
import { Button } from './Button.tsx'
import { Empty, LoadError, Loading } from './Feedback.tsx'
import { FoodImage } from './FoodImage.tsx'
import { FoodSheet } from './FoodSheet.tsx'

const PAGE_SIZE = 20

/** Menu dùng chung cho khách và waiter đặt giúp. Món được thêm vào giỏ `cartKey`. */
export function MenuBrowser({ cartKey }: { cartKey: string }) {
  const [categoryId, setCategoryId] = useState<number | null>(null)
  const [search, setSearch] = useState('')
  const [selected, setSelected] = useState<Food | null>(null)
  const keyword = useDebounced(search.trim())
  const addToCart = useCartStore((state) => state.add)

  const categories = useQuery({
    queryKey: ['menu', 'categories'],
    queryFn: () => api.get<Category[]>('/categories'),
    staleTime: 60_000,
  })
  const foods = useInfiniteQuery({
    queryKey: ['menu', 'foods', categoryId, keyword],
    queryFn: ({ pageParam }) =>
      api.get<Page<Food>>('/foods', {
        categoryId: categoryId ?? undefined,
        keyword: keyword || undefined,
        page: pageParam,
        size: PAGE_SIZE,
      }),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
    staleTime: 30_000,
  })

  const add = (food: Food, quantity: number, note: string) => {
    addToCart(cartKey, food, quantity, note)
    toast.success(`Đã thêm ${quantity} ${food.name}`)
  }

  const items = foods.data?.pages.flatMap((page) => page.content) ?? []
  // API đã xếp món theo danh mục, nên chỉ cần gom theo thứ tự xuất hiện
  // (không dùng Map.groupBy: iOS dưới 17.4 chưa hỗ trợ)
  const groups = new Map<string, Food[]>()
  for (const food of items) {
    const group = groups.get(food.categoryName)
    if (group) group.push(food)
    else groups.set(food.categoryName, [food])
  }

  return (
    <div>
      <div className="sticky top-0 z-10 -mx-4 border-b border-line bg-paper px-4 pt-3">
        <div className="relative">
          <Search className="absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted" aria-hidden />
          <input
            type="search"
            className="field pl-9"
            placeholder="Tìm món"
            aria-label="Tìm món"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </div>
        <div className="-mx-4 flex gap-2 overflow-x-auto px-4 py-3" role="group" aria-label="Danh mục">
          {[{ id: null, name: 'Tất cả' }, ...(categories.data ?? [])].map((category) => (
            <button
              key={category.id}
              type="button"
              aria-pressed={categoryId === category.id}
              onClick={() => setCategoryId(category.id)}
              className="min-h-10 shrink-0 rounded-full border border-line bg-white px-4 text-sm font-medium aria-pressed:border-leaf-700 aria-pressed:bg-leaf-700 aria-pressed:text-white"
            >
              {category.name}
            </button>
          ))}
        </div>
      </div>

      {foods.isPending && <Loading />}
      {foods.isError && items.length === 0 && (
        <LoadError error={foods.error} onRetry={() => void foods.refetch()} />
      )}
      {foods.isSuccess && items.length === 0 && (
        <Empty title="Không tìm thấy món nào">Thử từ khóa khác hoặc chọn danh mục khác.</Empty>
      )}

      {[...groups].map(([name, group]) => (
        <section key={name} className="mt-5">
          <h2 className="mb-2 text-lg font-bold">{name}</h2>
          <ul className="grid gap-3 sm:grid-cols-2">
            {group.map((food) => (
              <FoodCard
                key={food.id}
                food={food}
                onOpen={() => setSelected(food)}
                onQuickAdd={() => add(food, 1, '')}
              />
            ))}
          </ul>
        </section>
      ))}

      {foods.hasNextPage && (
        <div className="mt-5 text-center">
          <Button variant="secondary" loading={foods.isFetchingNextPage} onClick={() => void foods.fetchNextPage()}>
            Xem thêm món
          </Button>
        </div>
      )}

      {selected && (
        <FoodSheet
          food={selected}
          onClose={() => setSelected(null)}
          onAdd={(quantity, note) => {
            add(selected, quantity, note)
            setSelected(null)
          }}
        />
      )}
    </div>
  )
}

function FoodCard({ food, onOpen, onQuickAdd }: { food: Food; onOpen: () => void; onQuickAdd: () => void }) {
  const available = food.status === 'AVAILABLE'
  return (
    <li className="relative flex overflow-hidden rounded-xl border border-line bg-white">
      <button type="button" onClick={onOpen} className="flex min-w-0 flex-1 text-left hover:bg-leaf-50/50">
        <FoodImage
          src={food.imageUrl}
          className={`w-24 shrink-0 self-stretch ${available ? '' : 'opacity-50 grayscale'}`}
        />
        <span className={`flex min-w-0 flex-1 flex-col p-3 ${available ? '' : 'text-muted'}`}>
          <span className="font-semibold">{food.name}</span>
          <span className="mt-0.5 line-clamp-2 text-sm text-muted">{food.description}</span>
          <span className="mt-auto flex min-h-12 items-end pr-12 pb-1 font-bold tabular-nums">{formatMoney(food.price)}</span>
        </span>
      </button>
      {available ? (
        <button
          type="button"
          onClick={onQuickAdd}
          aria-label={`Thêm ${food.name} vào giỏ`}
          className="absolute right-2 bottom-2 grid size-10 place-items-center rounded-lg bg-leaf-700 text-white hover:bg-leaf-800"
        >
          <Plus className="size-5" aria-hidden />
        </button>
      ) : (
        <span className="absolute right-3 bottom-3 text-sm font-semibold text-chili-700">Hết món</span>
      )}
    </li>
  )
}
