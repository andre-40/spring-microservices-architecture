INSERT INTO products (sku, name, price) VALUES
    ('KEYBOARD-001', 'Teclado', 150.00),
    ('MOUSE-001', 'Mouse', 80.00)
ON CONFLICT (sku) DO NOTHING;
