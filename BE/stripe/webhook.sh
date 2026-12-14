stripe login --api-key 
stripe listen --events checkout.session.completed,checkout.session.expired,payment_intent.payment_failed --forward-to localhost:8080/api/payment/webhook

# for testing local
# Optional CLI fixture only; this does not pay or confirm an application order.
 stripe trigger checkout.session.completed
