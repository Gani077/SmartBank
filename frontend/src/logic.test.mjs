import test from 'node:test';import assert from 'node:assert/strict';import {validAmount,formatMoney,filterQuery} from './logic.mjs';
test('money input uses positive 2-place decimal limits',()=>{for(const x of ['1','0.01','1000.50','9999999999999.99'])assert.equal(validAmount(x),true);for(const x of ['0','-1','0.001','1e3','NaN','10000000000000',' 1'])assert.equal(validAmount(x),false);});
test('INR format',()=>assert.equal(formatMoney(150),'₹150.00'));
test('filter query excludes blanks and escapes input',()=>{const p=new URLSearchParams(filterQuery({type:'',reference:'a&b'},2));assert.equal(p.get('type'),null);assert.equal(p.get('reference'),'a&b');assert.equal(p.get('page'),'2');});
