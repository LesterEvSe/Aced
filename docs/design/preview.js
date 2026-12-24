// Shows a saved design page in a browser: fills the {{ holes }}, loops and conditions,
// and draws the page again when a button changes the state.

class DCLogic {
  constructor(props) {
    this.props = props;
    this.state = {};
  }

  setState(change) {
    this.state = { ...this.state, ...change };
    render();
  }
}

const HOLE = /\{\{\s*([\w.$]+)\s*\}\}/g;
const EVENTS = { onclick: 'click', onchange: 'input', onsubmit: 'submit' };

function lookUp(path, values) {
  if (path === 'true') return true;
  if (path === 'false') return false;

  let result = values;
  for (const part of path.split('.')) {
    result = result?.[part];
  }

  if (result === undefined) console.warn(`No value for ${path}`);
  return result;
}

function fillText(text, values) {
  return text.replace(HOLE, (hole, path) => lookUp(path, values) ?? '');
}

function valueOf(element, attribute, values) {
  const path = element.getAttribute(attribute).replace(/[{}\s]/g, '');
  return lookUp(path, values);
}

function fillAttributes(element, values) {
  for (const { name, value } of [...element.attributes]) {
    if (!value.includes('{{')) continue;

    if (name in EVENTS) {
      element.removeAttribute(name);
      element.addEventListener(EVENTS[name], lookUp(value.replace(/[{}\s]/g, ''), values));
      continue;
    }

    if (name === 'disabled') {
      element.disabled = valueOf(element, name, values);
      continue;
    }

    element.setAttribute(name, fillText(value, values));
  }
}

function fillChildren(element, values) {
  for (const child of [...element.childNodes]) {
    fillNode(child, values);
  }
}

function fillLoop(element, values) {
  const itemName = element.getAttribute('as');

  for (const item of valueOf(element, 'list', values)) {
    const copy = element.cloneNode(true);
    fillChildren(copy, { ...values, [itemName]: item });
    element.before(...copy.childNodes);
  }

  element.remove();
}

function fillCondition(element, values) {
  if (valueOf(element, 'value', values)) {
    fillChildren(element, values);
    element.before(...element.childNodes);
  }

  element.remove();
}

function fillNode(node, values) {
  if (node.nodeType === Node.TEXT_NODE) {
    node.data = fillText(node.data, values);
    return;
  }

  if (node.nodeType !== Node.ELEMENT_NODE) return;

  if (node.localName === 'sc-for') {
    fillLoop(node, values);
    return;
  }

  if (node.localName === 'sc-if') {
    fillCondition(node, values);
    return;
  }

  fillAttributes(node, values);
  fillChildren(node, values);
}

// Drawing replaces the text field, so the cursor has to be put back.
function restoreFocus(id, cursor) {
  const field = id && document.getElementById(id);
  if (!field) return;

  field.focus();
  if (field.setSelectionRange) field.setSelectionRange(cursor, cursor);
}

function render() {
  const { id, selectionStart } = document.activeElement;
  const page = template.cloneNode(true);

  fillNode(page, component.renderVals());
  document.querySelector('x-dc > div').replaceWith(page);

  restoreFocus(id, selectionStart);
}

function createComponent() {
  const code = document.querySelector('[data-dc-script]').textContent.trim();
  const createClass = new Function('DCLogic', `return (${code})`);
  const Component = createClass(DCLogic);

  const props = Object.fromEntries(new URLSearchParams(location.search));
  return new Component(props);
}

const template = document.querySelector('x-dc > div').cloneNode(true);
const component = createComponent();

document.body.style.background = '#000000';
render();
