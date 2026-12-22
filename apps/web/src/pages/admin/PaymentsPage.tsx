import type { Page, Payment, PaymentMethod, PaymentStatus } from '@restaurant/shared'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Badge } from '../../components/Badge.tsx'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Pagination } from '../../components/Pagination.tsx'
import { Table } from '../../components/Table.tsx'
import { api } from '../../lib/api.ts'
import { formatDateTime, formatMoney } from '../../lib/format.ts'
import { PAYMENT_METHOD, PAYMENT_STATUS } from '../../lib/labels.ts'

export function PaymentsPage() {
  const [status, setStatus] = useState('')
  const [method, setMethod] = useState('')
  const [page, setPage] = useState(0)
  const payments = useQuery({
    queryKey: ['payments', status, method, page],
    queryFn: () =>
      api.get<Page<Payment>>('/payments', { status: status || undefined, method: method || undefined, page }),
    placeholderData: keepPreviousData,
  })
  return (
    <>
      <PageHeader title="Thanh toán">
        <select
          className="field w-auto"
          aria-label="Trạng thái"
          value={status}
          onChange={(event) => {
            setStatus(event.target.value)
            setPage(0)
          }}
        >
          <option value="">Mọi trạng thái</option>
          {(Object.keys(PAYMENT_STATUS) as PaymentStatus[]).map((key) => (
            <option key={key} value={key}>
              {PAYMENT_STATUS[key].text}
            </option>
          ))}
        </select>
        <select
          className="field w-auto"
          aria-label="Phương thức"
          value={method}
          onChange={(event) => {
            setMethod(event.target.value)
            setPage(0)
          }}
        >
          <option value="">Mọi phương thức</option>
          {(Object.keys(PAYMENT_METHOD) as PaymentMethod[]).map((key) => (
            <option key={key} value={key}>
              {PAYMENT_METHOD[key]}
            </option>
          ))}
        </select>
      </PageHeader>
      <QueryView query={payments}>
        {(data) =>
          data.content.length === 0 ? (
            <Empty title="Chưa có thanh toán nào" />
          ) : (
            <>
              <Table head={['Bàn', 'Số tiền', 'Phương thức', 'Trạng thái', 'Tạo lúc', 'Nhận tiền lúc', 'Người thu']}>
                {data.content.map((payment) => (
                  <tr key={payment.id}>
                    <td className="font-semibold">{payment.tableNumber}</td>
                    <td className="tabular-nums">{formatMoney(payment.amount)}</td>
                    <td>{PAYMENT_METHOD[payment.method]}</td>
                    <td>
                      <Badge tone={PAYMENT_STATUS[payment.status].tone}>{PAYMENT_STATUS[payment.status].text}</Badge>
                    </td>
                    <td className="whitespace-nowrap">{formatDateTime(payment.createdAt)}</td>
                    <td className="whitespace-nowrap">{payment.paidAt ? formatDateTime(payment.paidAt) : ''}</td>
                    <td>{payment.confirmedByName ?? (payment.status === 'PAID' ? 'PayOS' : '')}</td>
                  </tr>
                ))}
              </Table>
              <Pagination data={data} onChange={setPage} />
            </>
          )
        }
      </QueryView>
    </>
  )
}
