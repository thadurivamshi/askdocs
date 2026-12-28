const $ = id => document.getElementById(id);
const form = $('form');
const input = $('question');
const send = form.querySelector('button');

form.addEventListener('submit', event => {
  event.preventDefault();
  if (!send.disabled) ask(input.value.trim());
});

$('examples').addEventListener('click', event => {
  if (event.target.tagName !== 'BUTTON' || send.disabled) return;
  input.value = event.target.textContent;
  ask(input.value);
});

async function ask(question) {
  if (!question) return;
  send.disabled = true;
  try {
    const response = await fetch('api/questions', {
      method: 'POST',
      headers: {'Content-Type': 'application/json'},
      body: JSON.stringify({question})
    });
    const body = await response.json();
    show(question, response.ok ? body : {text: body.detail || 'Something went wrong. Please try again.', sources: []}, response.ok);
  } catch {
    show(question, {text: 'The service could not be reached. Please try again.', sources: []}, false);
  } finally {
    send.disabled = false;
  }
}

// Text is always set with textContent, so nothing inside a document can run as code on this page.
function show(question, answer, worked) {
  $('asked').textContent = question;
  $('answer').textContent = answer.text;
  $('evidence').replaceChildren(...answer.sources.map(source => sourceCard(source, answer.text)));
  if (worked && !answer.answered) {
    $('evidence').append(element('p', 'The question was saved, so the owner can see what the documents are missing.', 'none'));
  }
  $('result').hidden = false;
}

function sourceCard(source, answerText) {
  const card = element('article', '', 'source');
  const title = element('h3', source.document + ' ');
  const place = source.page ? 'page ' + source.page : source.heading;
  if (place) title.append(element('span', place));
  const passage = element('p', '');
  const at = source.passage.indexOf(answerText);
  if (at < 0) {
    passage.textContent = source.passage;
  } else {
    passage.append(source.passage.slice(0, at), element('mark', answerText), source.passage.slice(at + answerText.length));
  }
  card.append(title, passage);
  return card;
}

function element(tag, text, className) {
  const node = document.createElement(tag);
  node.textContent = text;
  if (className) node.className = className;
  return node;
}

fetch('api/documents').then(r => r.json()).then(files => {
  $('files').replaceChildren(...files.map(file => {
    const row = element('li', '');
    row.append(element('span', file.name), element('span', file.passages + (file.passages === 1 ? ' passage' : ' passages')));
    return row;
  }));
}).catch(() => { $('files').textContent = 'The list could not be loaded.'; });
