package com.jwvoice.bible.speech

import org.json.JSONArray

/**
 * The only phrases Vosk is allowed to recognize, spelled with accents as the model
 * knows them. A word missing here can never be heard. "[unk]" absorbs everything else.
 */
internal object SpeechGrammar {

    private val books = listOf(
        "gênesis", "êxodo", "levítico", "números", "deuteronômio", "josué", "juízes",
        "rute", "samuel", "reis", "crônicas", "esdras", "neemias", "ester", "jó",
        "salmo", "salmos", "provérbios", "eclesiastes", "cântico de salomão", "cânticos",
        "cantares", "isaías", "jeremias", "lamentações", "ezequiel", "daniel", "oseias",
        "joel", "amós", "obadias", "abdias", "jonas", "miqueias", "naum", "habacuque",
        "sofonias", "ageu", "zacarias", "malaquias", "mateus", "marcos", "lucas", "joão",
        "atos", "atos dos apóstolos", "romanos", "coríntios", "gálatas", "efésios",
        "filipenses", "colossenses", "tessalonicenses", "timóteo", "tito", "filemom",
        "hebreus", "tiago", "pedro", "judas", "apocalipse", "revelação"
    )

    private val numbers = listOf(
        "um", "uma", "dois", "duas", "três", "quatro", "cinco", "seis", "sete", "oito",
        "nove", "dez", "onze", "doze", "treze", "quatorze", "catorze", "quinze",
        "dezesseis", "dezessete", "dezoito", "dezenove", "vinte", "trinta", "quarenta",
        "cinquenta", "sessenta", "setenta", "oitenta", "noventa", "cem", "cento",
        "primeiro", "primeira", "segundo", "segunda", "terceiro", "terceira"
    )

    // Connectors ("três a cinco", "até") and words commonly said around a reference
    private val others = listOf(
        "e", "a", "até", "ao", "capítulo", "versículo", "versículos",
        "abra", "abrir", "leia", "ler", "livro", "de", "em", "no", "[unk]"
    )

    val json: String = JSONArray(books + numbers + others).toString()
}
