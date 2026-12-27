# Fase 01 — Núcleo de dominio de fidelización

## Alcance y reparto

Esta fase implementa reglas puras de negocio en Java, con pruebas ejecutables
sin Spring ni MySQL. Es una base verificable para los módulos de Dereck; **no**
es todavía un MVP, API HTTP, interfaz, persistencia real ni integración Wallet.

No se cambian autenticación, registro público, gestión de usuarios/empresas,
QR/NFC, clientes ni perfil (RF-01, 02, 03, 04, 09, 10, 12, 20), asignados al
otro responsable. Tampoco se modifican el SQL compartido, el POM ni el arranque.

## Trazabilidad

| RF / HU | Código | Garantías verificadas | Pendiente |
|---|---|---|---|
| 05 / HU-05 | `billing.Periodicity` | Meses positivos y precio decimal exacto; cambio de precio sin mutar historial; desactivación | CRUD, roles, datos iniciales |
| 06 / HU-06-1/2 | `billing.Subscription`, `BillingPolicy` | Fechas, ausencia de solapamientos, alta distinta de renovación, aviso de 7 días y elegibilidad por empresa | JPA y transacciones, UI, política de cancelación de renovaciones futuras |
| 07 / HU-07-1/2 | `billing.Payment`, `BillingPolicy` | Pago positivo y anulación que conserva datos; consulta tenant | Persistencia, permisos, vista |
| 08 / HU-08 | `carddesign` | Diseño validado, metadatos de imagen, vista previa lógica y conflicto de meta | UI, comprobación bytes de imagen, almacenamiento, persistencia y sincronización |
| 11 / HU-11 | — | No implementado | Emitir y firmar pases, Google issuer, Apple PassKit, descarga y reintento |
| 13 / HU-13 | `loyalty.LoyaltyEngine` | Suma limitada a meta, estados y roles de dominio, repetición idempotente con historial | Transacción y restricción única en MySQL, API y UI |
| 14 / HU-14 | `loyalty` | Corrección negativa auditada, motivo obligatorio y solo administrador | Persistencia y UI |
| 15 / HU-15 | `loyalty` | Canje agotando meta, premio histórico, versión y rechazo sin saldo | Bloqueo persistente, concurrencia real e interfaz |
| 16 / HU-16 | `wallet.WalletUpdateTask` | Clave tenant/tarjeta/revisión/proveedor; política de reintento, terminales y tareas superadas | Outbox persistente, workers, proveedores reales y medición de 10 s |
| 17 / HU-17 | — | No implementado | Notificaciones, destinatarios, entregas y reintentos |
| 18 / HU-18 | — | Movimiento preparado como evento inmutable | Consulta, filtros, paginación, autorizaciones |
| 19 / HU-19 | — | No implementado | Indicadores y exportación XLSX |

## Contratos de integración

- El adaptador de seguridad del compañero obtiene identidad, rol y empresa del
  principal autenticado. Jamás acepta estos valores ni banderas de vigencia
  como autoridad desde el formulario/JSON del usuario. Debe verificar siempre
  usuario, empresa, cliente y tarjeta activos y pertenencia a la empresa.
- `BillingPolicy.activeSubscriptionOn(companyId, today, history)` determina
  elegibilidad. El reloj comercial se deriva del servidor (Costa Rica);
  una empresa vencida o cancelada no puede registrar clientes, otorgar sellos,
  canjear ni notificar, aunque conserve acceso de consulta según el RF-06.
- El registro público creará cliente y tarjeta con cero sellos en una única
  transacción futura. Usará el diseño publicado de su empresa y un ID de
  tarjeta duradero. La emisión Wallet es posterior; un fallo del proveedor
  no debe perder el registro. El QR/NFC de afiliación no autoriza movimientos.
- En alta de suscripción, `today` representa la fecha de negocio del servidor
  y `start` la fecha solicitada. Si hay una vigente hoy, únicamente corresponde
  renovar. Se conserva precio histórico con BigDecimal(10,2) y se interpreta el
  período como [inicio incluido, fin excluido), para que períodos adyacentes
  no se solapen. Cambiar precio afecta nuevos períodos, no pagos históricos.
  `scheduledRenewalOn` identifica un nuevo período contiguo ya programado.
- El diseño publicado requiere nombre/colores válidos; para que meta y premio
  sean los únicos campos de entrada obligatorios, el adaptador deberá proporcionar
  valores por defecto al faltar otros campos (nombre de comercio, fondo #FFFFFF,
  texto #000000). Las referencias de imágenes provienen de almacenamiento
  confiable; MIME y tamaño declarado (2 MB decimales) son solo validación previa.
  La subida debe limitar bytes reales, validar formato y decodificación segura.
- Guardar un cambio de meta requiere confirmación y revalidación transaccional
  del saldo máximo/población de la empresa. Una propuesta de meta menor que los
  sellos ya acumulados se marca como conflicto y no debe aplicarse automáticamente
  hasta que se acuerde una política de negocio. No borrar ni descartar sellos.
- **LoyaltyEngine** recibe contexto confiable, snapshot versionado y operación
  UUID estable. El adaptador debe bloquear/serializar o usar escritura optimista
  por versión, buscar la operación existente según (empresa, tarjeta, UUID)
  y persistir saldo + historial + outbox en una sola transacción. Un replay
  devuelve el movimiento original sin generar otro movimiento o tarea.
- La revisión de contenido Wallet es monotónica e independiente de la versión
  del saldo: también cambia al editar diseño/premio. Crear tareas por proveedor
  y revisión, asegurando unicidad. El worker serializa por (empresa, tarjeta,
  proveedor); una tarea obsoleta puede marcarse superada únicamente si la nueva
  está persistida. Una reclamación por fila no garantiza por sí sola el orden
  de los envíos al proveedor.
- El estado de pago no es una pasarela ni modifica automáticamente la vigencia;
  la documentación actual especifica registro manual y suscripción por período.

## Decisiones pendientes y migraciones

1. Acordar política si baja la meta por debajo de los sellos existentes.
2. Acordar si cancelar una suscripción vigente debe cancelar también una
   renovación futura. El núcleo cancela únicamente el período vigente elegido
   y conserva pagos/historial; no cancela sucesores silenciosamente.
3. Acordar los identificadores y el contrato de autenticación con el compañero.
   Usar IDs de base de datos en los adaptadores de servidor, no IDs del formulario.
4. Preparar migraciones coordinadas: unificar nombres SQL y charset utf8mb4;
   claves autogeneradas y not null donde corresponda; restricción de diseño
   único por empresa y tarjeta única por cliente; campos de cancelación/anulación,
   versionado y operaciones idempotentes; tabla outbox; índices tenant/fechas.
   Deben probarse con MySQL, incluidas carreras de alta/canje/correcciones y
   actualización de diseño. El esquema SQL inicial permanece intacto en esta fase.
5. Validar límites de fechas/horas y longitudes al mapear a MySQL; las fechas
   locales de billing ya respetan el intervalo DATE 1000..9999; los Instant
   requieren mapeo UTC y validación del tipo/tamaño de columna.

## Evidencia TDD

Línea base: repositorio `main` commit `193c10d380c05ed337e821b89377a7b867863677`,
sin estos módulos. Se redactaron tests antes de las clases de cada unidad;
el RED de compilación se verificó por símbolos de dominio ausentes. Luego
se implementaron las reglas y se realizaron revisiones cruzadas.

| Suite | RED o revisión | GREEN (checks) |
|---|---|---:|
| Billing | Clases ausentes; nueva firma y consulta de vigencia ausentes; alta futura con período vigente | 84 |
| CardDesign | Clases de diseño y preview ausentes | 75 |
| Loyalty | Clases ausentes; runtime RED en canje parcial, premio Unicode y replay inconsistente | 51 |
| Wallet | Clase ausente; transición de tarea superada ausente | 42 |
| DomainFlow | Composición puro-dominio: diseño + vigencia + sellos + canje + Wallet | 12 |
| **Total** | | **264** |

Revisiones de agentes independientes detectaron inconsistencias de alta/renovación,
canje parcial, longitud Unicode y revisión Wallet. Las correcciones se validaron
mediante ciclos RED/GREEN adicionales. Se incorporaron las decisiones de integración
y las restricciones pendientes sin implementar políticas de negocio no acordadas.

Comando reproducible desde la raíz:

```bash
bash scripts/check-domain.sh
```

Resultado observado (compilador javac 17.0.21.1, runtime Java 25.0.5.1):

```
BillingChecks: 84 checks passed
Card design checks passed: 75
LoyaltyChecks: 51 checks OK
WalletChecks: PASS (42 checks)
DomainFlowChecks: PASS (12 checks)
Dominio: todas las unidades verificadas.
```

Los `*Test.java` son puentes JUnit para integrar estas pruebas a Maven.
No se pudo ejecutar Maven ni iniciar MySQL en el entorno de trabajo. El
compilador disponible fue JDK 17 y el runtime JDK 25; el intento
`JDK_RELEASE=25 bash scripts/check-domain.sh` falló por
`release version 25 not supported`. Con JDK 25 instalado, repetir ese comando
y posteriormente `mvn test` contra una configuración de pruebas MySQL.
No hay porcentaje de cobertura medido ni pruebas HTTP/E2E/concurrencia
persistente o Wallet real en esta fase. Las 264 verificaciones son
comprobaciones unitarias y de composición de dominio, no 264 escenarios
de aceptación completos ni una certificación de producción.

## Próxima unidad

Coordinar el contrato de autenticación y las migraciones compartidas.
Implementar adaptadores JPA y servicios transaccionales de billing y loyalty,
con pruebas MySQL antes de habilitar endpoints de operación.
