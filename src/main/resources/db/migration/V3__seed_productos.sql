INSERT INTO productos (nombre, descripcion, precio, agotado, categoria_id, imagen_url) VALUES
('Limonada natural', 'Limonada preparada al momento', 7000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Bebidas'), NULL),
('Jugo de mango', 'Jugo natural de mango en agua', 8000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Bebidas'), NULL),
('Cafe americano', 'Cafe negro filtrado', 6000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Bebidas'), NULL),
('Gaseosa personal', 'Gaseosa fria en botella personal', 6500, FALSE, (SELECT id FROM categorias WHERE nombre = 'Bebidas'), NULL),
('Agua con gas', 'Agua mineral con gas', 5500, FALSE, (SELECT id FROM categorias WHERE nombre = 'Bebidas'), NULL),
('Té helado', 'Té frio de durazno', 7000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Bebidas'), NULL),

('Hamburguesa Bystro', 'Carne artesanal, queso, vegetales y salsa de la casa', 32000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Platos'), NULL),
('Pasta alfredo', 'Pasta corta con salsa alfredo y pollo', 29000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Platos'), NULL),
('Bowl vegetariano', 'Arroz, vegetales salteados, aguacate y salsa de hierbas', 26000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Platos'), NULL),
('Pechuga grill', 'Pechuga a la parrilla con acompanamiento', 31000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Platos'), NULL),
('Arroz marinero', 'Arroz con mixtura de mariscos y vegetales', 38000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Platos'), NULL),
('Costillas BBQ', 'Costillas de cerdo en salsa BBQ con papas', 42000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Platos'), NULL),

('Brownie con helado', 'Brownie tibio con helado de vainilla', 15000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Postres'), NULL),
('Cheesecake frutos rojos', 'Cheesecake frio con salsa de frutos rojos', 17000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Postres'), NULL),
('Flan de caramelo', 'Flan tradicional con caramelo', 12000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Postres'), NULL),
('Torta de chocolate', 'Porcion de torta humeda de chocolate', 16000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Postres'), NULL),
('Helado artesanal', 'Dos bolas de helado artesanal', 11000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Postres'), NULL),

('Empanadas mixtas', 'Tres empanadas con aji de la casa', 14000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Entradas'), NULL),
('Nachos Bystro', 'Nachos con queso, pico de gallo y guacamole', 22000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Entradas'), NULL),
('Alitas picantes', 'Seis alitas en salsa picante', 24000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Entradas'), NULL),
('Patacones con hogao', 'Patacones crocantes con hogao colombiano', 16000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Entradas'), NULL),
('Croquetas de yuca', 'Croquetas de yuca con salsa de cilantro', 15000, FALSE, (SELECT id FROM categorias WHERE nombre = 'Entradas'), NULL);
