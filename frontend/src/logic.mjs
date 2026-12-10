export function validAmount(value) { return /^(?:0|[1-9]\d{0,12})(?:\.\d{1,2})?$/.test(value) && Number(value)>0; }
export function formatMoney(value) {return new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',minimumFractionDigits:2}).format(Number(value??0));}
export function filterQuery(filters, page=0) {return new URLSearchParams({...Object.fromEntries(Object.entries(filters).filter(([,v])=>v!=='')),page:String(page),size:'20'}).toString();}
