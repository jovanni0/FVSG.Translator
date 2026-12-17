package processors

import data_types.Document
import data_types.Fragment
import data_types.Line
import data_types.Sentence



class PunctuationProcessor
{
    fun run(doc: Document): Document
    {
        val new_fragments = doc.fragments.map { fragment ->
            this.run(fragment)
        }

        return Document(new_fragments)
    }


    fun run(fragment: Fragment): Fragment
    {
        val new_lines = fragment.lines.map { line ->
            this.run(line)
        }

        return Fragment(new_lines)
    }


    fun run(line: Line): Line
    {
        val new_sentences = mutableListOf<Sentence>()

        if (line.sentences.size == 1 && line.sentences.first().words.size == 1 && line.sentences.first().words.first().isSceneBreak())
        {
            return Line(line.sentences)
        }

        var open_quotes = 0

        for (index in line.sentences.indices)
        {
            val sentence = line.sentences[index]
            val starts_inside_quote = open_quotes > 0

            if (index < line.sentences.size - 1)
            {
                val next_sentence = line.sentences[index + 1]

                val sentence_ending_hint = isCurrentSentenceEnding(next_sentence)

                new_sentences.add(this.run(sentence, sentence_ending_hint, starts_inside_quote))
            }
            else
            {
                new_sentences.add(this.run(sentence, true, starts_inside_quote))
            }

            val text = sentence.toString()
            open_quotes = (open_quotes + text.count { it == '“' } - text.count { it == '”' }).coerceAtLeast(0)
        }

//        val new_sentences = line.sentences.map { sentence ->
//            this.run(sentence)
//        }

        return Line(new_sentences)
    }


    /**
     * applies the sentence rules of the draft:
     * - every sentence ends with a period, also after `?`, `!` and `…` (S1, S2)
     * - the period goes inside the closing quote only if the sentence started inside that quote (S6)
     * - no comma between speech and its tag, on either side (S6): `“go,” she said, “now.”` -> `“go” she said “now”.`
     */
    fun run(sentence: Sentence, is_ending_hint: Boolean = true, starts_inside_quote: Boolean = false): Sentence
    {
        val started_inside = starts_inside_quote || (sentence.words.firstOrNull()?.isSpeechStart() ?: false)

        var speech_counter = 0
        var not_sentence_ends = setOf(
            ':',
            ';'
        )

        sentence.words.forEachIndexed { index, word ->
            if (word.head.contains('“'))
            {
                speech_counter++
            }

            if (word.tail.any { it in not_sentence_ends})
                return@forEachIndexed

            // no comma before a speech that follows its tag: `she said, “now”` -> `she said “now”`
            val next_word = sentence.words.getOrNull(index + 1)
            if (word.tail.endsWith(',') && !word.tail.contains('”') && next_word != null && next_word.isSpeechStart())
            {
                word.tail = word.tail.dropLast(1)
            }

            if (index == sentence.words.lastIndex && !word.tail.contains('.'))
            {
                if (!is_ending_hint)
                {
                    // the sentence continues into its tag (`“going?” she called`): nothing to add
                    return@forEachIndexed
                }

                word.insertPeriod(started_inside && speech_counter <= 1)
            }
            else if (word.tail.contains('.') && word.tail.contains('”') && (speech_counter > 1 || !started_inside))
            {
                word.shiftPeriodAfterEndQuotes()
            }
            else if (word.tail.contains(",”"))
            {
                word.tail = word.tail.replace(",”", "”")
            }
        }

        return sentence
    }


    fun isCurrentSentenceEnding(next_sentence: Sentence): Boolean
    {
        val special_words = setOf(
            "said",
            "asked",
            "yelled",
            "called",
            "asking"
        )

        val words = next_sentence.words

        if (words.size < 1)
        {
            return true
        }

        if (!words[0].isNameCase())
        {
            return false
        }

        val vision_end_index = (3).coerceAtMost(words.size)
        val in_vision_range = words.subList(0, vision_end_index)
        if (in_vision_range.any { it.body in special_words })
        {
            return false
        }

        return true
    }
}