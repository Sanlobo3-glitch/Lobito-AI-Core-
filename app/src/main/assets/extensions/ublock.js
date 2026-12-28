// uBlock Origin lite integrado
// Escanea la página en busca de banners de anuncios e iframes comunes y los elimina
setInterval(() => {
    // Regla 1: Iframe y divs de anuncios comunes
    document.querySelectorAll('iframe[src*="ads"], .ad-banner, [class*="advert"], [id*="ad_"]').forEach(el => el.remove())
    
    // Regla 2: Elementos de Google Ads
    document.querySelectorAll('[data-google-query-id], .adsbygoogle').forEach(el => el.remove())
}, 1000)
