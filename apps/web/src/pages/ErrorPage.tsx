import { isRouteErrorResponse, Link, useRouteError } from 'react-router'
import { Button } from '../components/Button.tsx'

export function ErrorPage() {
  const error = useRouteError()
  const notFound = isRouteErrorResponse(error) && error.status === 404
  return (
    <main className="grid min-h-dvh place-content-center gap-4 p-6 text-center">
      <h1 className="text-2xl font-bold">{notFound ? 'Không tìm thấy trang này' : 'Trang gặp lỗi'}</h1>
      <p className="text-muted">
        {notFound ? 'Đường dẫn có thể đã sai hoặc đã cũ.' : 'Tải lại trang thường sẽ giải quyết được.'}
      </p>
      {notFound ? (
        <Link to="/" className="font-semibold text-leaf-700 underline">
          Về trang chủ
        </Link>
      ) : (
        <Button className="mx-auto" onClick={() => location.reload()}>
          Tải lại trang
        </Button>
      )}
    </main>
  )
}
