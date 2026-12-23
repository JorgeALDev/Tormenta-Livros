package br.com.tormenta.companion.data.local

import br.com.tormenta.companion.domain.model.Book

/**
 * Acervo de leitura inicial do Tormenta Livros.
 * Entram aqui somente publicações que já possuem endereço de leitura cadastrado
 * no acervo do aplicativo. A página oficial da editora é metadado separado e nunca
 * substitui o endereço do leitor. Os leitores AnyFlip usam a rota principal para desktop,
 * sem o sufixo `/mobile/index.html`.
 */
object CatalogoInicial {
    val livros = listOf(
        Book(
            id = "livro-base",
            title = "Tormenta20 — Livro Básico (Jogo do Ano)",
            category = "Regras e referências",
            description = "Edição revisada do livro central de Tormenta20. Reúne criação de personagens, raças, classes, origens, perícias, poderes, equipamentos, magias, regras para jogadores e mestres, além da história e geografia de Arton.",
            readerUrl = "https://online.anyflip.com/jbukt/ljji/",
            coverLabel = "JOGO DO ANO",
            coverAsset = "covers/livro-base.png",
            officialPageUrl = "https://jamboeditora.com.br/produto/tormenta20-edicao-jogo-do-ano/",
            editionInfo = "Edição Jogo do Ano",
            authors = "Guilherme Dei Svaldi, J. M. Trevisan, Leonel Caldela, Marcelo Cassaro e Rafael Dei Svaldi"
        ),
        Book(
            id = "ameacas-de-arton",
            title = "Ameaças de Arton",
            category = "Criaturas e ameaças",
            description = "Livro de referência sobre criaturas e desafios de Arton.",
            readerUrl = "https://online.anyflip.com/arbyd/nccd/",
            coverLabel = "AMEAÇAS",
            coverAsset = "covers/ameacas-de-arton.png",
            officialPageUrl = "https://jamboeditora.com.br/produto/ameacas-de-arton/",
        ),
        Book(
            id = "atlas-de-arton",
            title = "Atlas de Arton",
            category = "Mundo e cenário",
            description = "História, regiões, povos e lugares de Arton.",
            readerUrl = "https://online.anyflip.com/ntfeh/tpky/",
            coverLabel = "ATLAS",
            coverAsset = "covers/atlas-de-arton.png",
            officialPageUrl = "https://jamboeditora.com.br/produto/atlas-de-arton/",
        ),
        Book(
            id = "deuses-de-arton",
            title = "Deuses de Arton",
            category = "Deuses e religião",
            description = "Referência sobre as divindades do cenário de Arton.",
            readerUrl = "https://online.anyflip.com/gjwhv/cfnx/",
            coverLabel = "DEUSES",
            coverAsset = "covers/deuses-de-arton.png",
            officialPageUrl = "https://jamboeditora.com.br/produto/tormenta20-deuses-de-arton/",
        ),
        Book(
            id = "herois-de-arton",
            title = "Heróis de Arton",
            category = "Personagens e opções",
            description = "Opções e referências para criar personagens.",
            readerUrl = "https://online.anyflip.com/gjwhv/zugl/",
            coverLabel = "HERÓIS",
            coverAsset = "covers/herois-de-arton.png",
            officialPageUrl = "https://jamboeditora.com.br/produto/tormenta20-herois-de-arton/",
        ),
        Book(
            id = "guia-de-deuses-menores",
            title = "Guia de Deuses Menores",
            category = "Deuses e religião",
            description = "Material complementar sobre divindades menores.",
            readerUrl = "https://online.anyflip.com/gjwhv/lxau/",
            coverLabel = "DEUSES MENORES",
            coverAsset = "covers/guia-deuses-menores.png",
            officialPageUrl = "https://jamboeditora.com.br/produto/tormenta20-guia-de-deuses-menores/",
            authors = "Elisa Guimarães, Guilherme Dei Svaldi, José Cerqueira, Miguel Souza, Rafael Dei Svaldi e Ricardo Berger"
        ),
        Book(
            id = "voz-das-mares",
            title = "A Voz das Marés",
            category = "Aventuras",
            description = "Aventura introdutória do Kit Introdutório oficial de Tormenta20. O leitor cadastrado aparece no AnyFlip sob o título 'Sobrevivendo ao Horror v1.2' e contém a aventura A Voz das Marés.",
            readerUrl = "https://online.anyflip.com/ltqmw/soyl/",
            coverLabel = "A VOZ DAS MARÉS",
            coverAsset = "covers/voz-das-mares.png",
            officialPageUrl = "https://jamboeditora.com.br/produto/tormenta20-kit-introdutorio/",
        ),
        Book(
            id = "guia-de-npcs",
            title = "Guia de NPCs",
            category = "Personagens e opções",
            description = "Material de apoio para mestres, reunindo personagens do cenário, NPCs e fichas para utilizar em aventuras de Tormenta20.",
            readerUrl = "https://online.anyflip.com/jdxne/tdhs/",
            coverLabel = "GUIA DE NPCs",
            coverAsset = "covers/guia-de-npcs.png",
            editionInfo = "Suplemento Tormenta20",
            officialPageUrl = "https://jamboeditora.com.br/produto/tormenta20-guia-de-npcs/",
            authors = "Davide Di Benedetto, Leonel Caldela, Guilherme Dei Svaldi, J. M. Trevisan, Marcelo Cassaro e Rafael Dei Svaldi"
        ),
        Book(
            id = "libertacao-de-valkaria",
            title = "A Libertação de Valkaria",
            category = "Aventuras",
            description = "Jornada Heroica adaptada para Tormenta20. Os aventureiros enfrentam vinte desafios associados às divindades do Panteão em uma missão para libertar Valkaria.",
            readerUrl = "https://online.anyflip.com/yfsba/eiav/",
            coverLabel = "LIBERTAÇÃO",
            coverAsset = "covers/libertacao-de-valkaria.png",
            editionInfo = "Jornada Heroica · Adaptação T20 · 2025",
            officialPageUrl = "https://jamboeditora.com.br/produto/tormenta20-jornada-heroica-a-libertacao-de-valkaria/",
            authors = "Marcelo Cassaro e equipe de Tormenta20"
        ),
        Book(
            id = "coracao-de-rubi",
            title = "Coração de Rubi",
            category = "Aventuras",
            description = "Jornada Heroica de Tormenta20 formada por seis aventuras conectadas, com exploração, desafios, personagens e ameaças em uma grande campanha.",
            readerUrl = "https://online.anyflip.com/fnvlm/zvox/",
            coverLabel = "CORAÇÃO DE RUBI",
            coverAsset = "covers/coracao-de-rubi.png",
            editionInfo = "Jornada Heroica · Tormenta20",
            officialPageUrl = "https://jamboeditora.com.br/produto/tormenta20-coracao-rubi/",
            authors = "Lucas Zorzo e equipe"
        )
    )
}
