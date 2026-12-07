# Política de moderación de fotos (S06)

Las fotos de objetos encontrados pueden mostrar datos personales (carnets, tarjetas, cuadernos con nombre).
UCB Encuentra aplica estas reglas antes de mostrar una foto a otras personas:

1. **El original es privado.** La foto completa (1024 px) se guarda en `found_item_photos` y solo la ve el staff
   (reglas de Firestore, S04). Sirve para comparar con el reclamo y entregar el objeto.
2. **La miniatura pública se revisa siempre.** Antes de publicar la miniatura del catálogo (320 px), el teléfono
   del staff lee el texto de la foto con ML Kit Text Recognition (sin internet) y **pixela** las líneas con:
   - números de carnet (CI, 5-8 dígitos con o sin extensión: LP, CB, SC…),
   - números de tarjeta (13-19 dígitos),
   - teléfonos bolivianos (6xxxxxxx / 7xxxxxxx, con o sin +591),
   - correos electrónicos,
   - "nombre: …", "a nombre de …", "titular …" y encabezados de documentos ("cédula de identidad", "carnet", "valid thru").
   El pixelado es de bloques grandes (16 px): no se puede revertir.
3. **Los documentos nunca tienen miniatura pública** (categoría Documentos: carnet universitario, cédula, tarjetas
   bancarias, otros). El estudiante ve solo el tipo, la zona y la fecha (S04) y responde las preguntas de control.
4. **Si el detector falla, no se publica.** Sin una miniatura revisada, el catálogo muestra el ícono de la categoría.
5. **La descripción tampoco es pública** (S04): no se escribe el nombre del dueño ni los datos del documento; lo que
   solo el dueño sabría va en las preguntas de control (V01).
6. **iOS:** todavía no sube fotos (H06), así que no publica nada sin revisar.
7. **Reportes indebidos:** si alguien ve un dato personal en el catálogo, avisa a Objetos Perdidos; el staff
   registra el cambio en la auditoría (S05) y vuelve a subir la foto.
