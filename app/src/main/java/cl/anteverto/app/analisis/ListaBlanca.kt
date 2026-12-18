package cl.anteverto.app.analisis

/**
 * Lista blanca de dominios oficiales chilenos.
 *
 * Basada en las instituciones más suplantadas en Chile según alertas de
 * PDI, CSIRT, IPS, CMF, SCJ y prensa (2025-2026).
 *
 * IMPORTANTE: revisar esta lista cada cierto tiempo. Las empresas cambian
 * de dominio y cualquier error aquí puede marcar un sitio real como peligroso
 * (o al revés). Más adelante esta lista se descargará desde el backend.
 */
object ListaBlanca {

    val dominios: List<DominioOficial> = listOf(
        // ---------- Bancos ----------
        DominioOficial("bancoestado.cl", "BancoEstado", Categoria.BANCO, listOf("bancoestado", "cuentarut")),
        DominioOficial("bancochile.cl", "Banco de Chile", Categoria.BANCO, listOf("bancochile", "bancodechile")),
        DominioOficial("santander.cl", "Banco Santander", Categoria.BANCO, listOf("santander")),
        DominioOficial("bci.cl", "Bci", Categoria.BANCO, listOf("bci")),
        DominioOficial("scotiabankchile.cl", "Scotiabank", Categoria.BANCO, listOf("scotiabank")),
        DominioOficial("itau.cl", "Itaú", Categoria.BANCO, listOf("itau")),
        DominioOficial("bancofalabella.cl", "Banco Falabella", Categoria.BANCO, listOf("bancofalabella")),
        DominioOficial("bancoripley.cl", "Banco Ripley", Categoria.BANCO, listOf("bancoripley")),
        DominioOficial("bancosecurity.cl", "Banco Security", Categoria.BANCO, listOf("bancosecurity")),
        DominioOficial("bice.cl", "Banco BICE", Categoria.BANCO, listOf("bice")),

        // ---------- Pagos ----------
        DominioOficial("mercadopago.cl", "Mercado Pago", Categoria.PAGOS, listOf("mercadopago")),
        DominioOficial("tenpo.cl", "Tenpo", Categoria.PAGOS, listOf("tenpo")),

        // ---------- Envíos ----------
        DominioOficial("correos.cl", "Correos de Chile", Categoria.ENVIOS, listOf("correoschile", "correos")),
        DominioOficial("chilexpress.cl", "Chilexpress", Categoria.ENVIOS, listOf("chilexpress")),
        DominioOficial("starken.cl", "Starken", Categoria.ENVIOS, listOf("starken")),
        DominioOficial("blue.cl", "Blue Express", Categoria.ENVIOS, listOf("blueexpress", "bluexpress")),
        DominioOficial("dhl.com", "DHL", Categoria.ENVIOS, listOf("dhl")),

        // ---------- Aduana ----------
        // Aduanas no cobra "tasas de despacho" por SMS ni contacta por envíos.
        DominioOficial("aduana.cl", "Servicio Nacional de Aduanas", Categoria.ADUANA, listOf("aduana", "aduanas")),

        // ---------- Gobierno ----------
        DominioOficial("sii.cl", "SII", Categoria.GOBIERNO, listOf("sii")),
        DominioOficial("tgr.cl", "Tesorería General de la República", Categoria.GOBIERNO, listOf("tgr", "tesoreria")),
        DominioOficial("chileatiende.gob.cl", "ChileAtiende", Categoria.GOBIERNO, listOf("chileatiende")),
        DominioOficial("claveunica.gob.cl", "ClaveÚnica", Categoria.GOBIERNO, listOf("claveunica")),
        DominioOficial("registrocivil.cl", "Registro Civil", Categoria.GOBIERNO, listOf("registrocivil")),

        // ---------- Beneficios sociales (bonos) ----------
        DominioOficial("ips.gob.cl", "Instituto de Previsión Social (IPS)", Categoria.BENEFICIOS_SOCIALES, listOf("ips")),
        DominioOficial("aportefamiliar.cl", "Aporte Familiar Permanente", Categoria.BENEFICIOS_SOCIALES, listOf("aportefamiliar", "bonomarzo")),
        DominioOficial("registrosocial.gob.cl", "Registro Social de Hogares", Categoria.BENEFICIOS_SOCIALES, listOf("registrosocial")),

        // ---------- Salud ----------
        DominioOficial("fonasa.cl", "Fonasa", Categoria.SALUD, listOf("fonasa")),

        // ---------- Reguladores ----------
        DominioOficial("cmfchile.cl", "Comisión para el Mercado Financiero (CMF)", Categoria.REGULADOR, listOf("cmf", "cmfchile")),
        DominioOficial("sernac.cl", "Sernac", Categoria.REGULADOR, listOf("sernac")),
        DominioOficial("scj.gob.cl", "Superintendencia de Casinos de Juego", Categoria.REGULADOR, listOf("scj", "superintendenciacasinos")),

        // ---------- Policía ----------
        DominioOficial("pdichile.cl", "PDI", Categoria.POLICIA, listOf("pdi", "pdichile")),
        DominioOficial("carabineros.cl", "Carabineros de Chile", Categoria.POLICIA, listOf("carabineros")),

        // ---------- Transporte (TAG y multas) ----------
        // Pasastesintag.cl nunca envía SMS.
        DominioOficial("pasastesintag.cl", "Pasaste sin TAG", Categoria.TRANSPORTE, listOf("pasastesintag", "tag", "multatag")),
        DominioOficial("conaset.cl", "Conaset", Categoria.TRANSPORTE, listOf("conaset")),

        // ---------- Juegos de azar ----------
        // Los casinos chilenos autorizados son PRESENCIALES. Un "casino online"
        // que use estos nombres es falso.
        DominioOficial("polla.cl", "Polla Chilena de Beneficencia", Categoria.JUEGOS_DE_AZAR, listOf("polla", "pollachilena", "loto")),
        DominioOficial("enjoy.cl", "Enjoy", Categoria.JUEGOS_DE_AZAR, listOf("enjoy", "casinoenjoy")),
        DominioOficial("dreams.cl", "Dreams", Categoria.JUEGOS_DE_AZAR, listOf("dreams", "monticello", "casinodreams")),
        DominioOficial("mundodreams.com", "Dreams", Categoria.JUEGOS_DE_AZAR, listOf("mundodreams")),
        DominioOficial("marinadelsol.cl", "Marina del Sol", Categoria.JUEGOS_DE_AZAR, listOf("marinadelsol")),

        // ---------- Retail ----------
        DominioOficial("mercadolibre.cl", "Mercado Libre", Categoria.RETAIL, listOf("mercadolibre")),
        DominioOficial("falabella.com", "Falabella", Categoria.RETAIL, listOf("falabella")),
        DominioOficial("ripley.cl", "Ripley", Categoria.RETAIL, listOf("ripley")),
        DominioOficial("paris.cl", "Paris", Categoria.RETAIL, listOf("paris")),
        DominioOficial("lider.cl", "Líder", Categoria.RETAIL, listOf("lider")),

        // ---------- Telecomunicaciones ----------
        DominioOficial("entel.cl", "Entel", Categoria.TELECOMUNICACIONES, listOf("entel")),
        DominioOficial("movistar.cl", "Movistar", Categoria.TELECOMUNICACIONES, listOf("movistar")),
        DominioOficial("wom.cl", "WOM", Categoria.TELECOMUNICACIONES, listOf("wom")),
        DominioOficial("clarochile.cl", "Claro", Categoria.TELECOMUNICACIONES, listOf("clarochile", "claro")),

        // ---------- Puntos y viajes ("tus puntos están por caducar") ----------
        DominioOficial("latam.com", "LATAM", Categoria.PUNTOS_Y_VIAJES, listOf("latam", "latampass")),
        DominioOficial("jetsmart.com", "JetSMART", Categoria.PUNTOS_Y_VIAJES, listOf("jetsmart")),
        DominioOficial("copec.cl", "Copec", Categoria.PUNTOS_Y_VIAJES, listOf("copec")),

        // ---------- Streaming ----------
        DominioOficial("netflix.com", "Netflix", Categoria.STREAMING, listOf("netflix"))
    )

    // Mapa para buscar rápido por dominio (más eficiente que recorrer la lista cada vez).
    private val porDominio: Map<String, DominioOficial> = dominios.associateBy { it.dominio }

    /**
     * Busca un dominio registrable en la lista blanca.
     * Acepta mayúsculas y "www." al inicio (ej. "WWW.BancoEstado.cl").
     *
     * @return el DominioOficial si es oficial, o null si no está en la lista.
     */
    fun buscar(dominio: String): DominioOficial? {
        val limpio = dominio.trim().lowercase().removePrefix("www.").trimEnd('.')
        return porDominio[limpio]
    }

    /** true si el dominio está en la lista blanca. */
    fun esOficial(dominio: String): Boolean = buscar(dominio) != null

    /** Todos los dominios oficiales de una categoría. */
    fun porCategoria(categoria: Categoria): List<DominioOficial> =
        dominios.filter { it.categoria == categoria }
}