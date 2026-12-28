(function() {
    function launchReader() {
        try {
            // Clonamos para no romper la web original
            var bodyClone = document.body.cloneNode(true);
            
            // Richard: Eliminamos quirúrgicamente lo que ensucia el modo libro
            const selectorsToRemove = [
                'script', 'style', 'noscript', 'iframe', 'header', 'footer', 'nav',
                '.infobox', '.metadata', '.mw-editsection', '.reference', 
                '.reflist', '.navbox', '.catlinks', '.asbox', '.noprint',
                'table:not([class*="article"])', 'aside', 'form', '.sidebar'
            ];
            
            selectorsToRemove.forEach(selector => {
                bodyClone.querySelectorAll(selector).forEach(el => el.remove());
            });

            // Extraemos solo el título y el contenedor de texto principal
            var title = document.title.split(' - Wikipedia')[0];
            var content = "";
            
            // Prioridad a contenedores de texto real
            var mainContent = bodyClone.querySelector('.mw-parser-output') || 
                              bodyClone.querySelector('article') || 
                              bodyClone;

            // Limpiamos atributos de estilo que fuerzan colores feos
            mainContent.querySelectorAll('*').forEach(el => {
                el.removeAttribute('style');
                el.removeAttribute('bgcolor');
            });

            content = mainContent.innerHTML;

            if (content.length > 100) {
                LobitoBridge.openReaderMode(title, content);
            } else {
                alert("Contenido insuficiente para modo libro.");
            }
        } catch (e) {
            console.error("Error en limpieza: " + e);
        }
    }
    launchReader();
})();
