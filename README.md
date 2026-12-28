# AskDocs

Ask a question in plain words and get an answer from a company's own documents, with the passage it came from. If the documents don't cover the question, it says so.

**This is a sample project.** It wasn't built for a client. The company in the sample documents, Brightwater Paddle Co., is invented.

![A question, its answer, and the passage it was taken from](docs/preview.png)

*A preview drawn from the app's real answers and styles.*

## Try it

You need Docker.

```
docker compose up --build
```

Open http://localhost:8080 and ask something. No AI account is needed: out of the box it answers by quoting the closest sentence.

## What it does

- Reads PDF, Markdown and text files, and keeps the page or heading of every passage.
- Shows the source with every answer, so a person can check it.
- Answers "I couldn't find that in the documents" when nothing matches, without calling the AI at all.
- Drops any AI answer that names a source it wasn't given.
- Keeps a list of the questions it couldn't answer, which shows the owner what to write next.
- Replaces a document when a new version is uploaded under the same name.

## How a question is answered

1. `PassageSearch` finds up to four passages with PostgreSQL full-text search. Rare words count for more than common ones, and a passage must cover at least half of the question.
2. `AnswerWriter` writes the answer from those passages only.
3. `QuestionService` checks that the sources are real, then sends the answer or says it found nothing.

There is no separate vector database to run or pay for. For a few hundred documents written in the same words people ask with, this is often enough. Its weak spot is a question in different words, as the test results below show.

## API

| Method | Address | Admin key | What it does |
|---|---|---|---|
| `POST` | `/api/questions` | no | Answers `{"question": "..."}` |
| `GET` | `/api/documents` | no | Lists the documents |
| `POST` | `/api/documents` | yes | Uploads a file, form field `file` |
| `DELETE` | `/api/documents/{id}` | yes | Removes a document |
| `GET` | `/api/questions/unanswered` | yes | Lists what it couldn't answer |

The admin key goes in the `X-Admin-Key` header. Set it with `ADMIN_KEY`. If you don't, the app makes one at startup and prints it in the log.

```
curl http://localhost:8080/api/questions \
  -H "Content-Type: application/json" \
  -d '{"question": "How long does a refund take?"}'
```

```json
{
  "answered": true,
  "text": "Refunds go back to the card you paid with and take up to five working days.",
  "sources": [{ "document": "booking-policy.md", "page": null, "heading": "Cancelling a trip", "passage": "..." }]
}
```

## Use an AI provider

Create a file named `.env` next to `compose.yaml`:

```
ANSWER_PROVIDER=claude
ANTHROPIC_API_KEY=your key
ANTHROPIC_MODEL=the model to use
```

To use another provider, write one class that implements `AnswerWriter`. Nothing else changes.

The Anthropic code is tested against a stand-in server, which checks the request and every kind of reply. It has not been run with a live key yet.

## Tests

```
mvn test
```

You need Java 21, Maven and Docker. The tests start a real PostgreSQL in a container.

`SearchQualityTest` asks 28 fixed questions about the sample documents. In the last run:

- 17 of the 20 questions that have an answer led to the right passage.
- All 8 questions without an answer were turned away.

The three misses use other words than the documents do, like "money back" for "refund". The settings were chosen with these same questions, so expect lower numbers on new ones. Adding search by meaning (embeddings) is the next step for a client whose customers ask in many different ways.

## Before real use

- Put the question page behind a login, or limit how often one visitor can ask. Each AI answer costs money.
- Change the database password in `compose.yaml`.
- Decide how long to keep unanswered questions, since people may type personal details.
- Scanned PDFs need text recognition (OCR) first.

## Built with

Java 21, Spring Boot 4, PostgreSQL 17, PDFBox, Flyway, Testcontainers and Docker.
