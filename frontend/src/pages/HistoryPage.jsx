import { useEffect, useMemo, useState } from 'react'
import AppSidebar from '../components/AppSidebar.jsx'
import {
  getInvoices,
  getMyInvoices,
  getMyPayments,
  getPayments,
  createPayment,
  getPayableItems,
  openMyReceiptPdf,
  openReceiptPdf,
} from '../api/historyApi.js'
import { getApartments } from '../api/residentApi.js'
import '../styles/history.css'
import '../styles/workflows.css'

function getStorage() {
  return localStorage.getItem('accessToken') ? localStorage : sessionStorage
}

const formatMoney = (value) =>
  value === null || value === undefined
    ? '—'
    : new Intl.NumberFormat('vi-VN').format(value) + ' VNĐ'

export default function HistoryPage({ onLogout, onNavigate }) {
  const storage = getStorage()
  const role = storage.getItem('role') || ''
  const username = storage.getItem('username') || ''
  const isResident = role === 'RESIDENT'

  const [tab, setTab] = useState('debt')
  const [apartments, setApartments] = useState([])
  const [filters, setFilters] = useState({
    year: '',
    month: '',
    apartmentId: '',
    fromDate: '',
    toDate: '',
    status: '',
  })
  const [invoices, setInvoices] = useState([])
  const [payments, setPayments] = useState([])
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)
  const [invoicePage, setInvoicePage] = useState(0)
  const [paymentPage, setPaymentPage] = useState(0)
  const [pageInfo, setPageInfo] = useState({ totalPages: 0, page: 0 })
  const [collectionApartmentId, setCollectionApartmentId] = useState('')
  const [payableItems, setPayableItems] = useState(null)
  const [collectionSelections, setCollectionSelections] = useState({})
  const [paymentMethod, setPaymentMethod] = useState('CASH')
  const [payerName, setPayerName] = useState('')
  const [paymentNote, setPaymentNote] = useState('')
  const [collectionLoading, setCollectionLoading] = useState(false)
  const [collecting, setCollecting] = useState(false)
  const [createdPayment, setCreatedPayment] = useState(null)

  const loadInvoices = async (page = 0, initial = false) => {
    if (!initial) {
      setLoading(true)
      setMessage(null)
    }
    try {
      const data = isResident
        ? await getMyInvoices({
            year: filters.year ? Number(filters.year) : undefined,
            month: filters.month ? Number(filters.month) : undefined,
            status: tab === 'invoices' ? filters.status || undefined : undefined,
            outstandingOnly: tab === 'debt',
            page,
            size: 20,
          })
        : await getInvoices({
            year: filters.year ? Number(filters.year) : undefined,
            month: filters.month ? Number(filters.month) : undefined,
            apartmentId: filters.apartmentId ? Number(filters.apartmentId) : undefined,
            status: tab === 'invoices' ? filters.status || undefined : undefined,
            outstandingOnly: tab === 'debt',
            page,
            size: 20,
          })
      setInvoices(data.content || [])
      setInvoicePage(data.page || page)
      setPageInfo({ page: data.page || page, totalPages: data.totalPages || 0 })
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể tải lịch sử hóa đơn.',
      })
    } finally {
      setLoading(false)
    }
  }

  const loadPayments = async (page = 0) => {
    setLoading(true)
    setMessage(null)
    try {
      const data = isResident
        ? await getMyPayments({
            fromDate: filters.fromDate || undefined,
            toDate: filters.toDate || undefined,
            page,
            size: 20,
          })
        : await getPayments({
            apartmentId: filters.apartmentId ? Number(filters.apartmentId) : undefined,
            fromDate: filters.fromDate || undefined,
            toDate: filters.toDate || undefined,
            page,
            size: 20,
          })
      setPayments(data.content || [])
      setPaymentPage(data.page || page)
      setPageInfo({ page: data.page || page, totalPages: data.totalPages || 0 })
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể tải lịch sử thanh toán.',
      })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    let cancelled = false
    const loadInitialData = async () => {
      try {
        const [invoiceData, apartmentData] = await Promise.all([
          isResident
            ? getMyInvoices({ page: 0, size: 20 })
            : getInvoices({ page: 0, size: 20 }),
          isResident ? Promise.resolve([]) : getApartments(),
        ])
        if (!cancelled) {
          setInvoices(invoiceData.content || [])
          setInvoicePage(invoiceData.page || 0)
          setPageInfo({ page: invoiceData.page || 0, totalPages: invoiceData.totalPages || 0 })
          setApartments(apartmentData)
        }
      } catch (error) {
        if (!cancelled) {
          setMessage({
            type: 'error',
            text: error.response?.data?.message || 'Không thể tải lịch sử hóa đơn.',
          })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void loadInitialData()
    return () => { cancelled = true }
  }, [isResident])

  const debtInvoices = useMemo(
    () => invoices.filter((invoice) => invoice.status !== 'PAID'),
    [invoices],
  )

  const openTab = (nextTab) => {
    setTab(nextTab)
    setPageInfo({ page: 0, totalPages: 0 })
    if (nextTab === 'payments') loadPayments(0)
    else if (nextTab !== 'collection') loadInvoices(0)
  }

  const selectCollectionApartment = async (value) => {
    setCollectionApartmentId(value)
    setPayableItems(null)
    setCollectionSelections({})
    setCreatedPayment(null)
    setMessage(null)
    if (!value) return
    setCollectionLoading(true)
    try {
      setPayableItems(await getPayableItems(Number(value)))
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể tải các khoản cần thu.',
      })
    } finally {
      setCollectionLoading(false)
    }
  }

  const collectableItems = [
    ...(payableItems?.unpaidInvoices || []).map((item) => ({
      key: `invoice-${item.invoiceId}`,
      kind: 'invoice',
      targetId: item.invoiceId,
      label: item.adjustmentSequence
        ? `Điều chỉnh #${item.adjustmentSequence} · ${String(item.billingMonth).padStart(2, '0')}/${item.billingYear}`
        : `Hóa đơn ${String(item.billingMonth).padStart(2, '0')}/${item.billingYear}`,
      detail: `Còn nợ ${formatMoney(item.remainingAmount)}`,
      remainingAmount: item.remainingAmount,
      lines: item.lines || [],
    })),
    ...(payableItems?.pendingContributions || []).map((item) => ({
      key: `contribution-${item.contributionId}`,
      kind: 'contribution',
      targetId: item.contributionId,
      label: item.campaignName || `Khoản đóng góp #${item.contributionId}`,
      detail: `Còn lại ${formatMoney(item.remainingAmount)}`,
      remainingAmount: item.remainingAmount,
    })),
    ...(payableItems?.openCampaigns || []).map((item) => ({
      key: `campaign-${item.campaignId}`,
      kind: 'campaign',
      targetId: item.campaignId,
      label: item.name,
      detail: item.suggestedAmount ? `Mức gợi ý ${formatMoney(item.suggestedAmount)}` : 'Đóng góp tự nguyện',
      remainingAmount: item.suggestedAmount || '',
    })),
  ]

  const selectedCollectionTotal = Object.values(collectionSelections)
    .filter((item) => item.checked)
    .reduce((total, item) => total + (Number(item.amount) || 0), 0)

  const submitPayment = async (event) => {
    event.preventDefault()
    const items = collectableItems
      .filter((item) => collectionSelections[item.key]?.checked)
      .map((item) => ({
        ...(item.kind === 'invoice' ? { invoiceId: item.targetId } : {}),
        ...(item.kind === 'contribution' ? { contributionId: item.targetId } : {}),
        ...(item.kind === 'campaign' ? { campaignId: item.targetId } : {}),
        amount: Number(collectionSelections[item.key].amount),
      }))
    if (!collectionApartmentId || items.length === 0 || items.some((item) => !Number.isFinite(item.amount) || item.amount <= 0)) {
      setMessage({ type: 'error', text: 'Chọn căn hộ, ít nhất một khoản thu và nhập số tiền hợp lệ.' })
      return
    }

    setCollecting(true)
    setMessage(null)
    try {
      const payment = await createPayment({
        apartmentId: Number(collectionApartmentId),
        paymentMethod,
        payerName: payerName.trim() || null,
        note: paymentNote.trim() || null,
        items,
      })
      setCreatedPayment(payment)
      setMessage({
        type: 'success',
        text: `Đã ghi nhận thanh toán ${payment.receiptNumber || ''} thành công.`,
      })
      setCollectionSelections({})
      setPayerName('')
      setPaymentNote('')
      setPayableItems(await getPayableItems(Number(collectionApartmentId)))
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể ghi nhận thanh toán.',
      })
    } finally {
      setCollecting(false)
    }
  }

  const openPdf = async (paymentId) => {
    try {
      const blob = isResident
        ? await openMyReceiptPdf(paymentId)
        : await openReceiptPdf(paymentId)
      const url = URL.createObjectURL(blob)
      window.open(url, '_blank', 'noopener,noreferrer')
      setTimeout(() => URL.revokeObjectURL(url), 60000)
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể mở biên lai PDF.',
      })
    }
  }

  const applyFilters = () => {
    if (tab === 'payments') loadPayments(0)
    else loadInvoices(0)
  }

  return (
    <main className="history-layout">
      <AppSidebar active="history" role={role} onNavigate={onNavigate} onLogout={onLogout} />

      <section className="history-content">
        <header className="history-header">
          <div>
            <p>TRA CỨU TÀI CHÍNH</p>
            <h1>Lịch sử nộp phí</h1>
          </div>
          <div className="history-account">{username} · {role}</div>
        </header>

        <div className="history-tabs">
          <button type="button" className={tab === 'debt' ? 'active' : ''} onClick={() => openTab('debt')}>Còn nợ</button>
          <button type="button" className={tab === 'invoices' ? 'active' : ''} onClick={() => openTab('invoices')}>Hóa đơn</button>
          <button type="button" className={tab === 'payments' ? 'active' : ''} onClick={() => openTab('payments')}>Lịch sử thanh toán</button>
          {!isResident && <button type="button" className={tab === 'collection' ? 'active' : ''} onClick={() => openTab('collection')}>Thu tiền</button>}
        </div>

        {tab !== 'collection' && <div className="history-toolbar">
          {tab !== 'payments' && (
            <>
              <input
                type="number"
                min="2000"
                max="2100"
                placeholder="Năm"
                value={filters.year}
                onChange={(event) => setFilters({ ...filters, year: event.target.value })}
              />
              <select value={filters.month} onChange={(event) => setFilters({ ...filters, month: event.target.value })}>
                <option value="">Tất cả tháng</option>
                {Array.from({ length: 12 }, (_, index) => index + 1).map((month) => (
                  <option key={month} value={month}>Tháng {month}</option>
                ))}
              </select>
            </>
          )}
          {tab === 'invoices' && (
            <select
              value={filters.status}
              onChange={(event) => setFilters({ ...filters, status: event.target.value })}
              aria-label="Lọc trạng thái hóa đơn"
            >
              <option value="">Mọi trạng thái</option>
              <option value="UNPAID">Chưa thanh toán</option>
              <option value="PARTIAL">Thanh toán một phần</option>
              <option value="PAID">Đã thanh toán</option>
            </select>
          )}
          {!isResident && tab !== 'payments' && (
            <select value={filters.apartmentId} onChange={(event) => setFilters({ ...filters, apartmentId: event.target.value })}>
              <option value="">Tất cả căn hộ</option>
              {apartments.map((apartment) => (
                <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>
              ))}
            </select>
          )}
          {tab === 'payments' && !isResident && (
            <select value={filters.apartmentId} onChange={(event) => setFilters({ ...filters, apartmentId: event.target.value })}>
              <option value="">Tất cả căn hộ</option>
              {apartments.map((apartment) => (
                <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>
              ))}
            </select>
          )}
          {tab === 'payments' && (
            <>
              <input type="date" value={filters.fromDate} onChange={(event) => setFilters({ ...filters, fromDate: event.target.value })} />
              <input type="date" value={filters.toDate} onChange={(event) => setFilters({ ...filters, toDate: event.target.value })} />
            </>
          )}
          <button type="button" className="history-search" onClick={applyFilters}>Tra cứu</button>
        </div>}

        {message && <div className={`history-message ${message.type}`}>{message.text}</div>}

        {tab === 'collection' ? (
          <form className="collection-layout" onSubmit={submitPayment}>
            <section className="collection-card">
              <div className="collection-heading">
                <div>
                  <p>GHI NHẬN THANH TOÁN</p>
                  <h2>Chọn căn hộ và khoản thu</h2>
                </div>
                {createdPayment && (
                  <button type="button" className="history-pdf" onClick={() => openPdf(createdPayment.id)}>
                    Mở biên lai PDF
                  </button>
                )}
              </div>
              <label className="collection-apartment">
                Căn hộ
                <select
                  required
                  value={collectionApartmentId}
                  onChange={(event) => selectCollectionApartment(event.target.value)}
                >
                  <option value="">Chọn căn hộ</option>
                  {apartments.map((apartment) => (
                    <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>
                  ))}
                </select>
              </label>
              {payableItems?.householdHeadName && (
              <p className="collection-household">Chủ sở hữu/đại diện: {payableItems.householdHeadName}</p>
              )}
              {collectionLoading ? (
                <p className="history-empty">Đang tải khoản phải thu...</p>
              ) : !collectionApartmentId ? (
                <p className="history-empty">Chọn căn hộ để xem hóa đơn và khoản đóng góp cần thu.</p>
              ) : collectableItems.length === 0 ? (
                <p className="history-empty">Căn hộ hiện không có khoản phải thu hoặc chiến dịch đang mở.</p>
              ) : (
                <div className="collection-items">
                  {collectableItems.map((item) => {
                    const selected = collectionSelections[item.key]?.checked || false
                    return (
                      <div className={`collection-item${selected ? ' selected' : ''}`} key={item.key}>
                        <label className="collection-item-choice">
                          <input
                            type="checkbox"
                            checked={selected}
                            onChange={(event) => setCollectionSelections((current) => ({
                              ...current,
                              [item.key]: event.target.checked
                                ? { checked: true, amount: item.remainingAmount }
                                : { ...current[item.key], checked: false },
                            }))}
                          />
                          <span>
                            <strong>{item.label}</strong>
                            <small>{item.detail}</small>
                            {item.lines?.map((line) => (
                              <small key={line.id}>
                                {line.descriptionSnapshot || line.feeTypeName}: {formatMoney(line.amount)}
                                {line.quantitySnapshot != null && line.unitLabelSnapshot
                                  ? ` (${line.quantitySnapshot} ${line.unitLabelSnapshot})`
                                  : ''}
                              </small>
                            ))}
                          </span>
                        </label>
                        <label className="collection-amount">
                          Số tiền (VNĐ)
                          <input
                            type="number"
                            min="0.01"
                            step="0.01"
                            disabled={!selected}
                            value={collectionSelections[item.key]?.amount ?? ''}
                            onChange={(event) => setCollectionSelections((current) => ({
                              ...current,
                              [item.key]: { checked: true, amount: event.target.value },
                            }))}
                          />
                        </label>
                      </div>
                    )
                  })}
                </div>
              )}
            </section>
            <section className="collection-card collection-payment-card">
              <h2>Thông tin thanh toán</h2>
              <label>
                Hình thức
                <select value={paymentMethod} onChange={(event) => setPaymentMethod(event.target.value)}>
                  <option value="CASH">Tiền mặt</option>
                  <option value="BANK_TRANSFER">Chuyển khoản</option>
                </select>
              </label>
              <label>
                Người nộp
                <input maxLength="100" value={payerName} onChange={(event) => setPayerName(event.target.value)} placeholder="Để trống dùng tên chủ sở hữu/đại diện" />
              </label>
              <label>
                Ghi chú
                <textarea maxLength="500" rows="3" value={paymentNote} onChange={(event) => setPaymentNote(event.target.value)} />
              </label>
              <div className="collection-total">
                <span>Tổng thu</span>
                <strong>{formatMoney(selectedCollectionTotal)}</strong>
              </div>
              <button type="submit" disabled={collecting || collectionLoading || !collectionApartmentId}>
                {collecting ? 'Đang ghi nhận...' : 'Xác nhận thu tiền'}
              </button>
            </section>
          </form>
        ) : loading ? (
          <p className="history-empty">Đang tải dữ liệu...</p>
        ) : tab === 'payments' ? (
          payments.length === 0 ? (
            <p className="history-empty">Chưa có giao dịch thanh toán.</p>
          ) : (
            <div className="history-table-wrap">
              <table className="history-table">
                <thead><tr><th>Mã biên lai</th><th>Căn hộ</th><th>Người nộp</th><th>Hình thức</th><th>Số tiền</th><th>Thời gian</th><th>Biên lai</th></tr></thead>
                <tbody>{payments.map((payment) => (
                  <tr key={payment.id}>
                    <td><strong>{payment.receiptNumber}</strong></td>
                    <td>{payment.roomNumber || payment.apartmentId}</td>
                    <td>{payment.payerName || '—'}</td>
                    <td>{payment.paymentMethod === 'CASH' ? 'Tiền mặt' : 'Chuyển khoản'}</td>
                    <td>{formatMoney(payment.totalAmount)}</td>
                    <td>{payment.paidAt ? new Date(payment.paidAt).toLocaleString('vi-VN') : '—'}</td>
                    <td><button type="button" className="history-pdf" onClick={() => openPdf(payment.id)}>PDF</button></td>
                  </tr>
                ))}</tbody>
              </table>
            </div>
          )
        ) : (
          (tab === 'debt' ? debtInvoices : invoices).length === 0 ? (
            <p className="history-empty">{tab === 'debt' ? 'Không có khoản phí còn nợ.' : 'Chưa có hóa đơn.'}</p>
          ) : (
            <div className="history-table-wrap">
              <table className="history-table">
                <thead><tr><th>Căn hộ</th><th>Chủ sở hữu</th><th>Kỳ thu</th><th>Tổng tiền</th><th>Đã nộp</th><th>Còn nợ</th><th>Trạng thái</th><th>Chi tiết</th></tr></thead>
                <tbody>{(tab === 'debt' ? debtInvoices : invoices).map((invoice) => (
                  <tr key={invoice.id}>
                    <td><strong>{invoice.roomNumber || invoice.apartmentId}</strong></td>
                    <td>{invoice.billedToName || '—'}</td>
                    <td>
                      {invoice.adjustmentSequence
                        ? `Điều chỉnh #${invoice.adjustmentSequence} · ${invoice.billingMonth}/${invoice.billingYear}`
                        : `Tháng ${invoice.billingMonth}/${invoice.billingYear}`}
                    </td>
                    <td>{formatMoney(invoice.totalAmount)}</td>
                    <td>{formatMoney(invoice.paidAmount)}</td>
                    <td>{formatMoney(invoice.remainingAmount)}</td>
                    <td><span className={`history-status ${String(invoice.status).toLowerCase()}`}>{invoice.status}</span></td>
                    <td>
                      <details>
                        <summary>Xem khoản thu</summary>
                        <div className="invoice-line-details">
                          {(invoice.lines || []).map((line) => (
                            <div key={line.id}>
                              <span>
                                {line.descriptionSnapshot || line.feeTypeName}
                                {line.quantitySnapshot != null && line.unitLabelSnapshot
                                  ? ` · ${line.quantitySnapshot} ${line.unitLabelSnapshot} × ${formatMoney(line.unitPriceSnapshot)}`
                                  : ''}
                              </span>
                              <strong>{formatMoney(line.amount)}</strong>
                            </div>
                          ))}
                        </div>
                      </details>
                    </td>
                  </tr>
                ))}</tbody>
              </table>
            </div>
          )
        )}

        {tab !== 'collection' && (tab === 'payments' ? payments.length > 0 : (tab === 'debt' ? debtInvoices.length > 0 : invoices.length > 0)) && (
          <div className="history-pagination">
            <button type="button" disabled={pageInfo.page <= 0} onClick={() => tab === 'payments' ? loadPayments(paymentPage - 1) : loadInvoices(invoicePage - 1)}>Trước</button>
            <span>Trang {pageInfo.page + 1}/{Math.max(pageInfo.totalPages, 1)}</span>
            <button type="button" disabled={pageInfo.page + 1 >= pageInfo.totalPages} onClick={() => tab === 'payments' ? loadPayments(paymentPage + 1) : loadInvoices(invoicePage + 1)}>Sau</button>
          </div>
        )}
      </section>
    </main>
  )
}
