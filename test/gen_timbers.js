const load = require('./refjs.js');
const L = load(['TIMBER_DATA']);
require('fs').writeFileSync('/home/claude/jv/res/timbers.json', JSON.stringify(L.TIMBER_DATA));
console.log(L.TIMBER_DATA.length, Object.keys(L.TIMBER_DATA[0]).join(','), [...new Set(L.TIMBER_DATA.flatMap((t) => Object.keys(t.fx)))].join(','));
