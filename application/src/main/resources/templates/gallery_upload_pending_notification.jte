@import static net.furizon.backend.infrastructure.templating.JteContext.*
@param String eventName
@param String link

@template.layout(title = localize("mail.gallery_pending_upload_notification.title"), content = @`
    <h2 class="title">${localize("mail.gallery_pending_upload_notification.title")}</h2>
    <p class="main-content">${localize("mail.gallery_pending_upload_notification.description", eventName)}</p>
    <a href="${link}" class="link">${link}</a>
`)