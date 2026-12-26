package com.personal.candadoweb.domain

private fun normalize(raw: String) = raw.trim().lowercase()
    .removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')

class AddBlockedUrlUseCase(private val repo: BlockRepository) {
    operator fun invoke(raw: String): Boolean {
        val pattern = normalize(raw)
        // Un patrón muy corto bloquearía casi todo, y es irreversible.
        if (pattern.length < 4 || ' ' in pattern) return false
        repo.add(BlockedUrl(pattern))
        return true
    }
}

class CheckUrlBlockedUseCase(private val repo: BlockRepository) {
    operator fun invoke(text: String): Boolean {
        val url = normalize(text)
        if (url.isEmpty()) return false
        val host = url.split('/', '?', '#', ':', ' ').first().trimEnd('.')
        return repo.getAll().any { (p) ->
            // Dominios por límite de host: "x.com" no debe bloquear "netflix.com".
            if ('.' in p && '/' !in p) host == p || host.endsWith(".$p") else p in url
        }
    }
}

class GenerateMathChallengeUseCase {
    operator fun invoke(): MathChallenge {
        val solution = List(3) { (11..99).random().toLong() }
        // Diagonal dominante: garantiza solución única.
        val rows = List(3) { i -> List(3) { j -> (if (i == j) (20..30).random() else (2..9).random()).toLong() } }
        val equations = rows.map { (a, b, c) ->
            val r = a * solution[0] + b * solution[1] + c * solution[2]
            "${a}x + ${b}y + ${c}z = $r"
        }
        val a = (11..99).random()
        val b = (11..99).random()
        val m = (101..997).random()
        val (x, y, z) = solution
        return MathChallenge(equations, a, b, m, (a * x * y + b * z * z) % m)
    }
}

class VerifyChallengeUseCase {
    operator fun invoke(challenge: MathChallenge, input: String) =
        input.trim().toLongOrNull() == challenge.answer
}
