import React, { useEffect, useState } from 'react'
import { createVerificationOrder, getVerificationStatus, verifyVerificationPayment } from './services/api'

function Premium() {
  const [loading, setLoading] = useState(false)
  const [verified, setVerified] = useState(false)
  const [message, setMessage] = useState('')

  useEffect(() => {
    let active = true
    getVerificationStatus()
      .then(status => { if (active) setVerified(Boolean(status.verified)) })
      .catch(error => { if (active) setMessage(error.message || 'Could not load verification status.') })
    return () => { active = false }
  }, [])

  function loadCheckout() {
    if (window.Razorpay) return Promise.resolve()
    return new Promise((resolve, reject) => {
      const script = document.createElement('script')
      script.src = 'https://checkout.razorpay.com/v1/checkout.js'
      script.async = true
      script.onload = resolve
      script.onerror = () => reject(new Error('Could not load Razorpay Checkout.'))
      document.body.appendChild(script)
    })
  }

  async function purchaseBlueTick() {
    setLoading(true)
    setMessage('')
    try {
      const order = await createVerificationOrder()
      await loadCheckout()
      const checkout = new window.Razorpay({
        key: order.keyId,
        amount: order.amount,
        currency: order.currency,
        name: 'Homie',
        description: 'Blue Tick verification',
        order_id: order.orderId,
        handler: async payment => {
          try {
            await verifyVerificationPayment({
              razorpayOrderId: payment.razorpay_order_id,
              razorpayPaymentId: payment.razorpay_payment_id,
              razorpaySignature: payment.razorpay_signature
            })
            const status = await getVerificationStatus()
            setVerified(Boolean(status.verified))
            if (status.verified) {
              setMessage('Payment successful. Your account is verified.')
              window.dispatchEvent(new Event('homie:verification-changed'))
            } else {
              setMessage('Payment received. Verification is still being confirmed.')
            }
          } catch (error) {
            setMessage(error.message || 'Payment verification failed. Please contact support if you were charged.')
          } finally {
            setLoading(false)
          }
        },
        modal: { ondismiss: () => setLoading(false) },
        theme: { color: '#0d6efd' }
      })
      checkout.on('payment.failed', response => {
        setMessage(response.error?.description || 'Payment failed. Please try again.')
        setLoading(false)
      })
      checkout.open()
    } catch (error) {
      setMessage(error.message || 'Could not start payment. Please try again.')
      setLoading(false)
    }
  }

  return (
    <div className="container py-5 my-5 border border-dark rounded-3" style={{ maxWidth: "430px" }}>
      <div className="text-center mb-4">
        <i className="bi bi-patch-check-fill text-primary fs-2"></i>
        <h3 className="fw-bold mt-2 mb-1">Get Verified</h3>
        <p className="text-secondary mb-0">Get a verified badge beside your username.</p>
      </div>

      <div className="mx-auto border rounded-4 p-4" style={{ maxWidth: "430px" }}>
        <div className="text-center mb-4"><span className="fs-1 fw-bold">₹10</span></div>
        <div className="d-flex align-items-center mb-4">
          <i className="bi bi-patch-check-fill text-primary fs-5 me-3"></i>
          <div>
            <div className="fw-semibold">Blue Tick verification</div>
            <small className="text-secondary">Show people that your account is verified.</small>
          </div>
        </div>
        {message && <div className={`small mb-3 ${verified ? 'text-success' : 'text-danger'}`} role="status">{message}</div>}
        <button className="btn btn-primary w-100 rounded-3" onClick={purchaseBlueTick} disabled={loading || verified}>
          {verified ? <><i className="bi bi-patch-check-fill me-2"></i>Verified</> : loading ? 'Starting payment…' : 'Get Blue Tick'}
        </button>
      </div>
    </div>
  )
}

export default Premium
