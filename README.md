# nimuapp-calendar-sync

Sincroniza los calendarios externos (links iCal de Airbnb, Vrbo, Booking.com) conectados en nimuapp-api. La plataforma manda sobre las reservas importadas:

- **Reserva nueva:** se crea, con la misma validación de cruces que un rental creado en la app.
- **Fechas cambiadas:** se actualizan. Si el rental ya está activo, solo cambia la fecha de salida.
- **Reserva que sale del calendario y no ha empezado:** se cancela.
- **Rental cancelado que vuelve al calendario:** se restaura.

## Flujo

1. nimuapp-api deja el calendario (o la propiedad y todos sus calendarios) en `PENDING` y publica `{"assetId": "...", "calendarId": "...", "trigger": "..."}` en el topic de calendarios.
   - Sin `calendarId`, se sincronizan todos los calendarios de la propiedad que estén en `PENDING`.
   - `trigger` dice quién la pidió: `AUTO` (al abrir la app, una vez al día por propiedad), `MANUAL` (el usuario sincroniza la propiedad) o `LINK` (un calendario conectado, con link cambiado o sincronizado con su botón).
2. Pub/Sub entrega el mensaje a `POST /pub-sub/push`.
3. El servicio reclama el trabajo con un update condicional (`PENDING` → `IN_PROGRESS`). Si llega dos veces, la segunda entrega se descarta.
4. Descarga el calendario sin bloquear nada.
5. Aplica los cambios a los rentals con el bloqueo de la propiedad (`pg_advisory_xact_lock`). nimuapp-api toma el mismo bloqueo al crear o editar un rental, así que las validaciones de cruces de los dos lados se ven entre sí.
6. Guarda el resultado (`SUCCESS`, `PARTIAL` o `FAILED`), el mensaje y el detalle (`last_sync_result`).

Las tablas son de nimuapp-api, que las crea y modifica. Este servicio no toca el esquema (`ddl-auto: none`).

## Notificaciones push

Cuando termina una sincronización pedida por un usuario (todas menos la automática), se le notifica a `requestedBy`, igual que las notificaciones de nimuapp-api y nimuapp-cronjob:

- Solo si tiene activadas las notificaciones `RESERVATION`.
- En su idioma (`messages_en` / `messages_es`). El texto depende del resultado (`SUCCESS`, `PARTIAL` o `FAILED`, también cuando falla en el último reintento).
- Se guarda en la tabla `notification` (tipo `ACTIVITY`, acción `ASSET_CALENDAR`, `entity_id` = la propiedad) y se envía a su dispositivo (`fcm_token`).
- Si la notificación falla, la sincronización no se afecta; solo queda en el log.
- Credenciales de Firebase: el secret `firebase-service-account`, montado en `/secret/firebase-service-account` como en nimuapp-cronjob. Sin él, el servicio sincroniza igual pero no envía notificaciones push.

## Errores y reintentos

| Caso | Resultado | ¿Reintenta? |
|---|---|---|
| Link no permitido, descarga fallida, calendario inválido | `FAILED` con el motivo | No |
| Propiedad inactiva o suscripción vencida | `FAILED` con el motivo | No |
| Reservas que no se pudieron crear o actualizar (cruces) | `PARTIAL`, con las reservas en el detalle | No |
| Error inesperado (base de datos caída...) | Vuelve a `PENDING` y responde 500 | Sí, hasta `NIMU_CALENDARS_MAXDELIVERYATTEMPTS` (3). En el último intento queda `FAILED` |
| Sincronización trabada en `PENDING` o `IN_PROGRESS` | Se puede reclamar de nuevo | Sí, pasados `NIMU_CALENDARS_SYNCSTALEMINUTES` (15) |

## Infraestructura (por ambiente)

1. **Topic** de Pub/Sub para calendarios, separado del de video. Su id va en el secret `pub-sub-calendar-topic-id`, que lee nimuapp-api.
2. **Suscripción push** al topic:
   - Endpoint: `https://<url de Cloud Run>/pub-sub/push`
   - Autenticación: OIDC, con una cuenta de servicio con `roles/run.invoker` sobre este servicio (el servicio es privado).
   - Ack deadline: 600 s, igual al timeout de Cloud Run.
   - Dead-letter policy con su topic. Sin ella, Pub/Sub no envía `deliveryAttempt` y el servicio no sabe cuál es el último intento. Pub/Sub exige un mínimo de 5 intentos; el servicio deja `FAILED` en el 3.
   - Retry policy: backoff exponencial (por ejemplo, de 10 s a 300 s).
3. **Cloud Run:** desplegado con `cloudbuild-stg.yaml` / `cloudbuild-prod.yaml`.
   - Concurrencia 4: cada sincronización usa hasta 2 conexiones a la base y el pool es de 10.

## Variables de entorno

| Variable | Valor por defecto | Para qué |
|---|---|---|
| `NIMU_CALENDARS_GUESTUSERID` | (obligatoria) | Usuario huésped de los rentals sincronizados |
| `NIMU_CALENDARS_SYNCSTALEMINUTES` | 15 | Minutos para dar por trabada una sincronización (mismo valor que nimuapp-api) |
| `NIMU_CALENDARS_MAXDELIVERYATTEMPTS` | 3 | Entregas antes de dejarla en `FAILED` |
| `NIMU_CALENDARS_DOWNLOADTIMEOUTSECONDS` | 60 | Tiempo máximo de una descarga |
| `NIMU_CALENDARS_ALLOWEDDOMAINS` | airbnb.com, vrbo.com, booking.com | Dominios permitidos |
| `NIMU_SUBSCRIPTION_EXPIRATIONGRACEHOURS` | 24 | Margen de vencimiento de la suscripción (mismo valor que nimuapp-api) |
| `DB_CONN_URL`, `DB_USER`, `DB_PASSWORD` | secrets | Base de datos |
