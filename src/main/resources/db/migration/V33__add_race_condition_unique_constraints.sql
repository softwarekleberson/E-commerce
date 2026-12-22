-- PRE-FLIGHT (execute and review before applying this migration):
-- SELECT customer_id, COUNT(*) FROM tb_cart GROUP BY customer_id HAVING COUNT(*) > 1;
-- SELECT reservation_id, COUNT(*) FROM tb_order_items GROUP BY reservation_id HAVING COUNT(*) > 1;
-- SELECT reservation_id, COUNT(*) FROM tb_replacement GROUP BY reservation_id HAVING COUNT(*) > 1;
-- SELECT order_id, COUNT(*) FROM tb_payment WHERE order_id IS NOT NULL GROUP BY order_id HAVING COUNT(*) > 1;
-- Resolve any returned rows with an explicit data-retention decision before migration.

CREATE UNIQUE INDEX uq_cart_customer ON tb_cart(customer_id);
CREATE UNIQUE INDEX uq_order_item_reservation ON tb_order_items(reservation_id);
CREATE UNIQUE INDEX uq_replacement_reservation ON tb_replacement(reservation_id);
CREATE UNIQUE INDEX uq_payment_order ON tb_payment(order_id);
