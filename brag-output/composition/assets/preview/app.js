/* Mavo UI replica v2 — 1:1 with the Android app (ui/screens/*.kt, Navigation.kt, Theme.kt).
   Sample data only. No backend, no GST calculation. Edits live in memory for this page session. */
"use strict";
const fmtINR = n => "₹" + Number(n||0).toLocaleString("en-IN",{minimumFractionDigits:2,maximumFractionDigits:2});
const $ = (s,r=document) => r.querySelector(s);
const $$ = (s,r=document) => [...r.querySelectorAll(s)];
let _dp = "";
const fid = id => _dp + id;
const devPrefix = r => r?.id==="tablet-device" ? "t-" : r?.id==="phone-device" ? "p-" : "";
const byFid = (id,r=document) => (r||document).querySelector("#"+devPrefix(r)+id);
const esc = s => String(s??"").replace(/[&<>"]/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]));
const initials = n => String(n||"?").split(/\s+/).slice(0,2).map(w=>w[0]).join("").toUpperCase();
const avCls = i => "av-"+(i%3+1);

/* ---------- sample data ---------- */
const PARTIES = [
  {id:"p1",name:"Sharma General Store",type:"Customer",phone:"98765 43210",email:"sharma.store@mail.com",state:"Rajasthan",city:"Jaipur",pin:"302001",addr:"12, Market Road",gstin:"08AAKCS1234F1Z5",pan:"AAKCS1234F",credit:"50000",terms:"15 days",opening:"0",notes:"",bal:18450,dr:true},
  {id:"p2",name:"Patel Traders",type:"Supplier",phone:"99887 76655",email:"patel.traders@mail.com",state:"Gujarat",city:"Ahmedabad",pin:"380001",addr:"4, Mill Road",gstin:"24AAKCP5678G1Z2",pan:"AAKCP5678G",credit:"100000",terms:"30 days",opening:"5000",notes:"",bal:32000,dr:false},
  {id:"p3",name:"Aisha Boutique",type:"Customer",phone:"98123 44556",email:"aisha@mail.com",state:"Maharashtra",city:"Mumbai",pin:"400001",addr:"9, Linking Road",gstin:"",pan:"",credit:"25000",terms:"7 days",opening:"0",notes:"",bal:7250,dr:true},
  {id:"p4",name:"Metro Wholesale",type:"Supplier",phone:"99001 22334",email:"metro.wholesale@mail.com",state:"Delhi",city:"Delhi",pin:"110001",addr:"22, Chandni Chowk",gstin:"07AAKCM9012H1Z9",pan:"AAKCM9012H",credit:"200000",terms:"45 days",opening:"0",notes:"",bal:51200,dr:false},
  {id:"p5",name:"Ravi Kirana",type:"Customer",phone:"97420 88990",email:"ravi.kirana@mail.com",state:"Karnataka",city:"Bengaluru",pin:"560001",addr:"3, MG Road",gstin:"29AAKCR3456J1Z3",pan:"AAKCR3456J",credit:"10000",terms:"7 days",opening:"0",notes:"",bal:0,dr:true},
];
const PRODUCTS = [
  {id:"i1",name:"Atta 10kg",price:425,stock:38,unit:"bag",threshold:10},
  {id:"i2",name:"Sugar 1kg",price:45,stock:6,unit:"packet",threshold:20},
  {id:"i3",name:"Turmeric 200g",price:62,stock:120,unit:"packet",threshold:30},
  {id:"i4",name:"Mustard Oil 1L",price:185,stock:4,unit:"bottle",threshold:12},
  {id:"i5",name:"Notebook A4 (200 pages)",price:85,stock:54,unit:"pc",threshold:15},
  {id:"i6",name:"Basmati Rice 5kg",price:560,stock:22,unit:"bag",threshold:10},
];
let VOUCHERS = [
  {id:"v1",no:"INV-1042",type:"SALE",label:"Tax Invoice",party:"Sharma General Store",date:"24/12/2026",amt:12480,status:"Unpaid",items:[{pid:"i1",qty:20,price:425},{pid:"i3",qty:64,price:62}]},
  {id:"v2",no:"PUR-0318",type:"PURCHASE",label:"Purchase Invoice",party:"Patel Traders",date:"23/12/2026",amt:46000,status:"Paid",items:[{pid:"i6",qty:50,price:560}]},
  {id:"v3",no:"REC-0091",type:"RECEIPT",label:"Receipt",party:"Aisha Boutique",date:"23/12/2026",amt:7250,status:"Received",items:[]},
  {id:"v4",no:"QT-077",type:"QUOTATION",label:"Quotation",party:"Ravi Kirana",date:"22/12/2026",amt:9800,status:"Draft",items:[{pid:"i2",qty:100,price:45}]},
  {id:"v5",no:"PAY-0440",type:"PAYMENT",label:"Payment",party:"Metro Wholesale",date:"21/12/2026",amt:20000,status:"Paid",items:[]},
];
const TYPES = [
  ["QUOTATION","Quotation","Create estimate or quote","file-text"],["SALES_ORDER","Sales Order","Confirm customer order","arrow-left-right"],
  ["PROFORMA","Proforma Invoice","Draft invoice for approval","clipboard-list"],["DELIVERY_CHALLAN","Delivery Challan","Record goods dispatch","truck"],
  ["SALE","Tax Invoice","Record sales to customers","receipt-text"],["RECEIPT","Receipt","Receive customer payments","hand-coins"],
  ["CREDIT_NOTE","Credit Note","Issue credit to party","undo-2"],["DEBIT_NOTE","Debit Note","Raise debit against party","redo-2"],
  ["INCOME","Income","Track incoming funds","coins"],["EXPENSE","Expense","Record a business expense","receipt"],
  ["PAYMENT","Payment","Record outgoing payments","credit-card"],["PETTY_CASH","Petty Cash","Record small cash expenses","wallet"],
  ["PURCHASE_ORDER","Purchase Order","Place order with supplier","store"],["GOODS_RECEIPT_NOTE","Goods Receipt Note","Record goods received","package"],
  ["PURCHASE","Purchase Invoice","Record purchases from suppliers","building-2"],["MATERIAL_NOTE","Material In/Out","Transfer stock between godowns","arrow-left-right"],
  ["REJECTION_NOTE","Rejection In/Out","Record rejected items","undo-2"],["INQUIRY","Inquiry / RFQ","Request price from supplier","message-circle-question"],
  ["JOURNAL","Journal","Manual ledger adjustment","pencil"],
];
const LEDGER_ROWS = [
  ["01/12/2026","Opening balance","","₹10,000.00 Cr"],
  ["05/12/2026","Tax Invoice INV-1042","₹12,480.00 Cr","₹22,480.00 Cr"],
  ["18/12/2026","Receipt REC-0091","₹4,000.00 Dr","₹18,480.00 Cr"],
  ["24/12/2026","Tax Invoice INV-1057","₹6,030.00 Cr","₹24,510.00 Cr"],
];
const KPIS = [
  ["Sales",284500,"#8CE025","sales"],["Purchase",196200,"#DC3545","purchase"],["Gross margin",88300,"#198754","margin"],
  ["Receivables",25700,"#198754","parties"],["Payables",83200,"#DC3545","parties"],["Cash Account",18450,"#198754","bank_cash"],
  ["Bank & UPI",92300,"#8CE025","bank_cash"],["Inventory",142750,"#495057","products"],["GST",31180,"#8CE025","reports"],
];
const REPORTS = [
  ["TRIAL","Trial Balance","Statement of accounts with balances","Financials","₹4,68,700.00","report_detail","Trial Balance"],
  ["PL","Profit & Loss Account","Your business performance summary","Financials","₹88,300.00","report_detail","Trading & Profit & Loss Statement"],
  ["BALANCE","Balance Sheet","Assets, liabilities and equity","Financials","₹3,12,450.00","report_detail","Balance Sheet Statement"],
  ["GST","GST Summary Status","Input & output tax summary","Others","₹31,180.00","report_detail","GST Register Summary"],
  ["RECEIVABLES","Outstanding Receivables","Client dues and pending invoices","Others","₹25,700.00","report_detail","Outstanding Receivables Ledger"],
  ["PAYABLES","Outstanding Payables","Supplier dues and pending bills","Others","₹83,200.00","report_detail","Outstanding Payables Ledger"],
  ["STOCK","Stock Report","Current stock, full details and low stock","Operations","₹1,42,750.00","lowstock",""],
  ["LEDGER","Ledger Books","Chart of accounts and ledger balances","Financials","6 accounts","ledger_books",""],
  ["EXPENSES","Expenses","Track operating expenses and export the register","Operations","₹17,690.00","expenses",""],
  ["INCOME","Income","Track operating income and export the register","Operations","₹4,740.00","incomes",""],
];

/* ---------- state ---------- */
const S = {
  tab:"dashboard", stack:[], dark:false, motion:true,
  voucherFilter:"All", partyTab:"all", bankTab:"cash",
  searchOpen:false, sheet:null, dialog:null, toast:null,
  draft:null, cart:{}, partyForm:null, productForm:null, bankForm:null, expForm:null,
  billParty:null, qProducts:"", qTypes:"",
};
const screen = () => S.stack.length ? S.stack[S.stack.length-1] : {name:S.tab};
const go = (name,params={}) => { S.stack.push({name,...params}); S.sheet=null; window.scrollTo(0,0); render(); };
const back = () => { S.stack.pop(); render(); };
const toTab = t => { S.tab=t; S.stack=[]; S.sheet=null; render(); };
let toastTimer=null;
function toast(msg){ S.toast=msg; render(); clearTimeout(toastTimer); toastTimer=setTimeout(()=>{S.toast=null;render();},2400); }

/* ---------- components ---------- */
const badgeCls = v => v.status==="Draft" ? "b-draft" : v.type==="SALE" ? "b-sale" : v.type==="PURCHASE" ? "b-purchase" : v.type==="RECEIPT" ? "b-receipt" : v.type==="PAYMENT" ? "b-payment" : "b-lime";
const topbar = (title,sub="",createAct="") => `
  <div class="topbar">
    <button class="icon-btn" data-act="back" aria-label="Back">${icon("arrow-left",22)}</button>
    <div class="grow"><h2>${esc(title)}</h2></div>
    ${createAct?`<button class="icon-btn lime hdr-create" data-act="${createAct}" aria-label="Create">${icon("plus",24)}</button>`:""}
  </div>`;
const homeHead = () => `
  <div class="home-head"><div class="row">
    <img class="mark" src="assets/logo/mavo-mark.svg" alt="Mavo logo">
    <div><div class="fy">FY 2026–27</div><div class="date">25 Dec</div></div>
    <span class="biz-top">Sharma Traders</span>
    <button class="bell-btn" data-act="notifications" aria-label="Notifications">${icon("bell",24)}<span class="dot"></span></button>
  </div><div class="biz biz-below">Sharma Traders</div></div>`;
const listRow = (av,title,meta,right,act="",extra="") => `
  <button class="row-card" ${act?`data-act="${act}"`:""} ${extra}>
    ${av?`<span class="avatar ${av[1]||"av-2"}">${String(av[0]).startsWith("<svg")?av[0]:esc(av[0])}</span>`:""}
    <span class="grow"><b>${esc(title)}</b><span>${esc(meta)}</span></span>
    <span class="right">${right}</span>
  </button>`;
const field = (label,id,val,ph="",extra="") => `<div class="field"><label for="${fid(id)}">${label}</label><input id="${fid(id)}" data-fid="${id}" value="${esc(val??"")}" placeholder="${esc(ph)}" ${extra}></div>`;
const searchField = (id,ph,val="") => `<div class="search-field">${icon("search",20)}<input id="${fid(id)}" data-fid="${id}" type="search" value="${esc(val)}" placeholder="${esc(ph)}" autocomplete="off"></div>`;
const secHead = (t,seeAct="") => `<div class="sec-head"><h3 class="sec">${t}</h3>${seeAct?`<button class="seeall" data-act="${seeAct}">See all</button>`:""}</div>`;
const empty = (ic,t,s) => `<div class="empty"><div class="disc">${icon(ic,28)}</div><b>${t}</b><p class="small">${s}</p></div>`;

/* ---------- Home ---------- */
const dashLabel = t => ({SALE:"Sale",PURCHASE:"Purchase",SALE_RETURN:"Sale return",PURCHASE_RETURN:"Purchase return",CREDIT_NOTE:"Credit note",DEBIT_NOTE:"Debit note",RECEIPT:"Receipt",PAYMENT:"Payment",JOURNAL:"Journal",INCOME:"Income",EXPENSE:"Expense"})[t] || t.toLowerCase().replace(/_/g," ").replace(/^./,c=>c.toUpperCase());
const dashSign = t => ["SALE","RECEIPT","INCOME","PURCHASE_RETURN","DEBIT_NOTE"].includes(t) ? "+ " : ["PURCHASE","PAYMENT","EXPENSE","SALE_RETURN","CREDIT_NOTE"].includes(t) ? "− " : "";
const sparkSVG = (color,seed) => {
  const pts=[[0,62],[18,54],[36,58],[54,42],[72,46],[90,30],[100,34]];
  const line=pts.map(p=>`${p[0]*3.1},${p[1]*0.9}`).join(" ");
  return `<svg class="spark" viewBox="0 0 310 70" preserveAspectRatio="none" aria-hidden="true">
    <defs><linearGradient id="sg${seed}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${color}" stop-opacity=".28"/><stop offset="1" stop-color="${color}" stop-opacity=".04"/></linearGradient></defs>
    <line x1="192" y1="0" x2="192" y2="70" stroke="var(--divider)" stroke-opacity=".7"/>
    <polygon points="${line} 310,70 0,70" fill="url(#sg${seed})"/>
    <polyline points="${line}" fill="none" stroke="${color}" stroke-width="3" stroke-linejoin="round" stroke-linecap="round"/></svg>`;
};
function scrDashboard(){
  return homeHead()+`<div class="pad">
    <div class="kpi-row">${KPIS.map((k,i)=>`
      <button class="kpi" data-act="kpi" data-i="${i}">
        <span><span class="k-label">${k[0]}</span><span class="k-div" style="display:block"></span></span>
        <span class="k-val">${fmtINR(k[1])}</span>
        ${sparkSVG(k[2],i)}
      </button>`).join("")}</div>

    <div class="quickrow" style="margin-top:16px">
      ${[["Products","package","products"],["Chart of Accounts","book-open","ledger_books"],["Reports","clipboard-list","reports"]]
        .map(q=>`<button data-act="goto" data-to="${q[2]}"><span class="quick-ic">${icon(q[1],24)}</span>${q[0]}</button>`).join("")}
      <button data-act="goto-type"><span class="quick-ic hero">${icon("plus",26)}</span>Create</button>
    </div>

    <div class="sec-head"><h3 class="sec">Recent</h3><button class="seeall" style="color:var(--secondary)" data-act="goto-vouchers">View all</button></div>
    <div class="group-card">
      <div style="display:flex;justify-content:space-between;background:var(--sunken);padding:8px 16px;font-size:13px;font-weight:700;color:var(--secondary)"><span>Name</span><span>Amount</span></div>
      ${VOUCHERS.slice(0,6).map((v,i)=>`
      <button class="row-card" style="border:0;border-radius:0;box-shadow:none;${i?'border-top:1px solid var(--divider);':''}" data-act="voucher" data-id="${v.id}">
        <span class="grow"><b>${esc(v.party)}</b><span>${dashLabel(v.type)} - ${v.no}</span></span>
        <b class="num" style="font-size:16px">${dashSign(v.type)}${fmtINR(v.amt)}</b>
      </button>`).join("")}
    </div>
  </div>`;
}

/* ---------- Vouchers ---------- */
const typeIcon = t => ({SALE:"receipt-text",PURCHASE:"building-2",PURCHASE_ORDER:"store",RECEIPT:"hand-coins",PAYMENT:"credit-card",QUOTATION:"file-text",SALES_ORDER:"arrow-left-right",PROFORMA:"clipboard-list",DELIVERY_CHALLAN:"truck",CREDIT_NOTE:"undo-2",DEBIT_NOTE:"redo-2",INCOME:"coins",EXPENSE:"receipt",PETTY_CASH:"wallet",GOODS_RECEIPT_NOTE:"package",MATERIAL_NOTE:"arrow-left-right",REJECTION_NOTE:"undo-2",INQUIRY:"message-circle-question",JOURNAL:"pencil"})[t]||"receipt-text";
function voucherRows(list){
  if(!list.length) return `<div class="empty"><b>No vouchers yet</b><p class="small">Tap + to create your first voucher</p></div>`;
  return `<div class="stack">${list.map(v=>`
    <button class="row-card" style="padding:16px" data-act="voucher" data-id="${v.id}">
      <span class="circle-ic wash">${icon(typeIcon(v.type),18)}</span>
      <span class="grow"><span style="display:flex;align-items:center;gap:8px;min-width:0"><b style="display:inline">${esc(v.party)}</b>${v.status==="Draft"?`<span class="badge b-draft b-draft-lg">DRAFT</span>`:""}</span><span style="margin-top:4px">${dashLabel(v.type)} · ${v.no}</span></span>
      <span class="right"><b>${fmtINR(v.amt)}</b><br><span class="sub">${v.date}</span></span>
    </button>`).join("")}</div>`;
}
function scrVouchers(){
  const seg=["All","Posted","Drafts"];
  let list=VOUCHERS.filter(v=>S.voucherFilter==="All" ? true : S.voucherFilter==="Drafts" ? v.status==="Draft" : v.status!=="Draft");
  if(S.vType&&S.vType!=="All") list=list.filter(v=>v.type===S.vType);
  if(S.vSort==="Amount") list=[...list].sort((a,b)=>b.amt-a.amt);
  return topbar("Vouchers","","goto-type") + `<div class="pad">
    <div class="segmented">${seg.map(f=>`<button class="${S.voucherFilter===f?"on":""}" data-act="v-filter" data-f="${f}">${f}</button>`).join("")}</div>
    <div style="height:16px"></div>
    <div class="filter-sort">
      <button data-act="v-cycle-filter">${icon("list-filter",20)} Filter · ${S.vType&&S.vType!=="All"?dashLabel(S.vType):"All"}</button>
      <button data-act="v-cycle-sort">${icon("arrow-up-down",20)} Sort · ${S.vSort==="Amount"?"Amount":"Date"}</button>
    </div>
    <div style="height:8px"></div>
    <div id="${fid("v-list")}">${voucherRows(list)}</div>
  </div>`;
}
function scrVoucherDetail(v){
  return topbar(v.label,`${v.no} · ${v.date}`) + `<div class="pad">
    <div class="card">
      <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:12px">
        <span class="grow"><b style="font-size:17px">${esc(v.party)}</b><span>${v.no} · ${v.date}</span></span>
        <span class="badge ${badgeCls(v)}">${v.status}</span></div>
      <div class="dashed"></div>
      <div style="display:flex;justify-content:space-between;font-size:16px"><span class="muted">Amount</span><b class="num">${fmtINR(v.amt)}</b></div>
      ${(v.items||[]).length?`<div class="dashed"></div>${v.items.map(it=>{const p=PRODUCTS.find(x=>x.id===it.pid);return p?`<div style="display:flex;justify-content:space-between;margin:6px 0"><span>${esc(p.name)} <span class="tiny">× ${it.qty}</span></span><b class="num">${fmtINR(it.qty*it.price)}</b></div>`:"";}).join("")}`:""}
    </div>
    <div style="height:14px"></div>
    <button class="btn-primary" data-act="open-invoice" data-id="${v.id}">${icon("receipt-text",20)} View invoice / ticket</button>
    <div style="height:10px"></div>
    <div class="btn-row">
      <button class="btn-ghost" data-act="edit-voucher" data-id="${v.id}">${icon("pencil",18)} Edit</button>
      <button class="btn-ghost" data-act="delete-voucher" data-id="${v.id}" style="color:var(--danger)">${icon("trash-2",18)} Delete</button>
    </div>
  </div>`;
}
const ticketHTML = v => `
  <div class="ticket">
    <div class="brand">Sharma Traders</div>
    <div style="text-align:center" class="tiny">12, Market Road, Jaipur · 98765 43210</div>
    <div class="dashed"></div>
    <div style="text-align:center;font-family:Manrope;font-weight:800;letter-spacing:.06em;font-size:14px">${esc((v.label||"").toUpperCase())}</div>
    <div style="display:flex;justify-content:space-between;margin-top:10px">
      <span><span class="tiny">Customer</span><br><b>${esc(v.party)}</b></span>
      <span style="text-align:right"><span class="tiny">Date</span><br><b class="num">${v.date}</b><br><span class="tiny">${esc(v.no)}</span></span></div>
    <div class="dashed"></div>
    <table class="mini"><tr><th>Item</th><th class="r">Qty</th><th class="r">Unit Price</th><th class="r">Total</th></tr>
    ${((v.items&&v.items.length)?v.items:[{pid:"i1",qty:2,price:425},{pid:"i3",qty:10,price:62}]).map(it=>{const p=PRODUCTS.find(x=>x.id===it.pid);return p?`<tr><td>${esc(p.name)}</td><td class="r num">${it.qty}</td><td class="r num">${fmtINR(it.price)}</td><td class="r num"><b>${fmtINR(it.qty*it.price)}</b></td></tr>`:"";}).join("")}
    </table>
    <div class="dashed"></div>
    <div style="display:flex;justify-content:space-between;margin:5px 0"><span class="muted">Sub Total</span><b class="num">${fmtINR(v.amt)}</b></div>
    <div style="display:flex;justify-content:space-between;font-size:17px"><b>Net Total</b><b class="num">${fmtINR(v.amt)}</b></div>
    <div class="tiny" style="margin-top:8px;text-align:center">Thank you for your business · Made with Mavo</div>
  </div>`;
function scrInvoice(v){
  const convertible=["QUOTATION","PROFORMA","DELIVERY_CHALLAN","SALES_ORDER"].includes(v.type);
  return topbar("Document Viewer") + `<div class="pad">
    <div style="display:flex;align-items:center;gap:8px;max-width:540px;margin:0 auto 12px">
      <button class="icon-btn" data-act="zoom-out" aria-label="Zoom out">${icon("zoom-out",20)}</button>
      <span class="num" style="font-weight:700;min-width:52px;text-align:center">${S.zoom||100}%</span>
      <button class="icon-btn" data-act="zoom-in" aria-label="Zoom in">${icon("zoom-in",20)}</button>
      <span class="tiny" style="margin-left:auto">${esc(v.no)}</span>
    </div>
    <div style="transform:scale(${(S.zoom||100)/100});transform-origin:top center">${ticketHTML(v)}</div>
    <div style="height:16px"></div>
    ${convertible?`<button class="btn-primary" style="max-width:540px;margin:0 auto 10px" data-act="convert-voucher" data-id="${v.id}">${icon("repeat",19)} Convert to Tax Invoice</button>`:""}
    <div class="btn-row" style="max-width:540px;margin:0 auto">
      <button class="btn-ghost" data-act="toast-share">${icon("share-2",18)} Share</button>
      <button class="btn-ghost" data-act="toast-saveas">${icon("download",18)} Save As</button>
      <button class="btn-dark" data-act="toast-print">${icon("printer",18)} Print</button>
    </div>
    <div style="height:10px"></div>
    <button class="btn-ghost" style="max-width:540px;margin:0 auto" data-act="edit-voucher" data-id="${v.id}">${icon("pencil",18)} Edit</button>
  </div>`;
}

/* ---------- Parties ---------- */
function scrParties(){
  const list = PARTIES.filter(p=>S.partyTab==="all"||(S.partyTab==="Overdue"?p.bal>15000:p.type===S.partyTab));
  const sum = PARTIES.reduce((a,p)=>a+(p.dr?p.bal:0),0), pay = PARTIES.reduce((a,p)=>a+(p.dr?0:p.bal),0);
  const sumCard=(label,amt,act)=>`<button class="card" style="flex:1;text-align:left;padding:16px" data-act="party-sum" data-t="${act}">
      <div style="font-size:12px;font-weight:700;color:var(--tertiary);letter-spacing:.5px">${label}</div>
      <div style="font-family:Manrope;font-size:19px;font-weight:600;margin-top:8px" class="num">${fmtINR(amt)}</div></button>`;
  return topbar("Parties","","party-new") + `<div class="pad">
    <div class="segmented">${[["all","All"],["Customer","Customer"],["Supplier","Supplier"],["Overdue","Overdue"]].map(t=>`<button class="${S.partyTab===t[0]?"on":""}" data-act="party-tab" data-t="${t[0]}">${t[1]}</button>`).join("")}</div>
    <div style="height:16px"></div>
    <div style="display:flex;gap:16px">${sumCard("To Collect",sum,"Customer")}${sumCard("To Pay",pay,"Supplier")}</div>
    <div style="height:16px"></div>
    ${list.length?`<div class="group-card">
      <div style="display:flex;justify-content:space-between;background:var(--sunken);padding:16px;font-size:13px;font-weight:700;color:var(--secondary)"><span>Names &amp; Details</span><span>Amount</span></div>
      <div style="height:1px;background:var(--divider)"></div>
      ${list.map((p,i)=>`
      <button class="plain-row" data-act="party" data-id="${p.id}" ${i?"style='border-top:1px solid var(--divider)'":""}>
        <span class="circle-ic wash">${icon("user",20)}</span>
        <span class="grow"><b>${esc(p.name)}</b><span style="margin-top:4px">${p.type}${p.phone?" · "+esc(p.phone):""}</span></span>
        <b class="num" style="font-size:13px;color:${!p.bal?"var(--secondary)":p.dr?"var(--danger)":"var(--success-deep)"}">${p.bal?fmtINR(p.bal)+" "+(p.dr?"Dr":"Cr"):"Settled"}</b>
      </button>`).join("")}</div>`
    :`<div class="card compact" style="text-align:center;color:var(--secondary);font-size:13px">No matching parties found.</div>`}
  </div>`;
}
function scrPartyDetail(p){
  return topbar(p.name,`${p.type} · ${p.state}`) + `<div class="pad">
    <div class="card">
      <div class="tiny">CURRENT BALANCE</div>
      <div style="font-family:Manrope;font-size:28px;font-weight:800;letter-spacing:-.02em" class="num">${p.bal?fmtINR(p.bal)+(p.dr?" Dr":" Cr"):"Settled"}</div>
      <div class="small muted" style="margin-top:6px">${icon("phone",15)} ${esc(p.phone)} &nbsp;·&nbsp; ${icon("mail",15)} ${esc(p.email||"—")}</div>
      ${p.gstin?`<div class="small muted">GSTIN ${esc(p.gstin)}</div>`:""}
    </div>
    <div class="btn-row" style="margin-top:12px">
      <button class="btn-ghost" data-act="party-edit" data-id="${p.id}">${icon("pencil",18)} Edit</button>
      <button class="btn-ghost" data-act="toast-call">${icon("phone",18)} Call</button>
      <button class="btn-ghost" data-act="toast-mail">${icon("mail",18)} Email</button>
    </div>
    <div style="height:10px"></div>
    <button class="btn-ghost" data-act="party-delete" data-id="${p.id}" style="color:var(--danger)">${icon("trash-2",18)} Delete party</button>
    ${secHead("Ledger statement")}
    <div class="group-card"><table class="mini">
      <tr><th>Date</th><th>Particulars</th><th class="r">Balance</th></tr>
      ${LEDGER_ROWS.map(r=>`<tr><td>${r[0]}</td><td>${r[1]}<br><span class="tiny">${r[2]}</span></td><td class="r"><b>${r[3]}</b></td></tr>`).join("")}
    </table></div>
    <div style="height:14px"></div>
    <button class="btn-primary" data-act="goto-type">${icon("plus",20)} New voucher for this party</button>
  </div>`;
}
function scrPartyForm(){
  const f=S.partyForm||{};
  const isNew=!f.id;
  const F=(label,id,val,ph="",extra="")=>field(label,id,val,ph,extra);
  return topbar(isNew?"Add Party":"Edit Party", isNew?"Customer or supplier details":"Update party details") + `<div class="pad">
    <div class="field"><label>Type</label>
      <div class="segmented">${["Customer","Supplier"].map(t=>`<button class="${(f.type||"Customer")===t?"on":""}" data-act="party-type" data-t="${t}">${t}</button>`).join("")}</div></div>
    ${F("Party Name","pf-name",f.name,"e.g. Sharma General Store")}
    ${F("Phone Number","pf-phone",f.phone,"98765 43210",'inputmode="tel"')}
    ${F("Email Address","pf-email",f.email,"name@mail.com",'inputmode="email"')}
    ${F("Address","pf-addr",f.addr,"Street, area")}
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
      ${F("City","pf-city",f.city,"Jaipur")}${F("PIN Code","pf-pin",f.pin,"302001",'inputmode="numeric"')}
    </div>
    ${F("State","pf-state",f.state,"Rajasthan")}
    ${F("GSTIN (Optional)","pf-gstin",f.gstin,"08AAKCS1234F1Z5")}
    ${F("PAN Number (Optional)","pf-pan",f.pan,"AAKCS1234F")}
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
      ${F("Credit Limit (₹)","pf-credit",f.credit,"50000",'inputmode="decimal"')}
      ${F("Payment Terms / Credit Days","pf-terms",f.terms,"15 days")}
    </div>
    ${F("Opening Balance (₹)","pf-balance",f.bal??"","0",'inputmode="decimal"')}
    <div class="field"><label for="${fid("pf-notes")}">Notes (Optional)</label><textarea id="${fid("pf-notes")}" data-fid="pf-notes" rows="2">${esc(f.notes||"")}</textarea></div>
    <button class="btn-primary" data-act="party-save">${icon("check",20)} ${isNew?"Add party":"Save changes"}</button>
  </div>`;
}

/* ---------- Products ---------- */
const productRows = list => list.length ? `<div class="stack">${list.map(p=>`
  <div class="row-card" style="cursor:pointer" data-act="product" data-id="${p.id}">
    <span class="grow"><b>${esc(p.name)}</b>
      <span style="margin-top:4px">HSN: ${p.hsn||"N/A"} | Unit: ${p.unit}</span>
      <span style="margin-top:4px">${p.stock} ${p.unit}</span></span>
    <span class="right" style="display:flex;align-items:center;gap:4px">
      <span style="text-align:right">
        <span class="tiny" style="display:block">Sale</span><b style="font-size:13px">${fmtINR(p.price)}</b>
        <span class="tiny" style="display:block;margin-top:6px">Purchase</span><b style="font-size:13px">${fmtINR(p.pp||Math.round(p.price*0.85))}</b>
      </span>
      <button class="icon-btn" style="width:44px;height:44px;background:none;border:0;box-shadow:none;color:var(--tertiary)" data-act="product-edit" data-id="${p.id}" aria-label="Edit ${esc(p.name)}">${icon("pencil",20)}</button>
    </span>
  </div>`).join("")}</div>`
  : empty("search","No products found","Try a different search.");
function scrProducts(){
  const q=(S.qProducts||"").toLowerCase();
  const list=q?PRODUCTS.filter(p=>p.name.toLowerCase().includes(q)):PRODUCTS;
  return topbar("Products","","product-new") + `<div class="pad" style="padding-bottom:0">
    <div id="${fid("p-list")}">${productRows(list)}</div>
    <div style="height:16px"></div>
  </div>
  <div class="sticky-bottom" id="${fid("p-search")}">${searchField("q-products","Search products",S.qProducts||"")}</div>`;
}
function scrProductForm(){
  const f=S.productForm||{};
  return topbar(f.id?"Edit Product":"Add Product", f.id?"Update item details":"New item to sell or buy") + `<div class="pad">
    ${field("Product Name","pr-name",f.name,"e.g. Atta 10kg")}
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
      ${field("Sale Price (₹)","pr-price",f.price,"425",'inputmode="decimal"')}
      ${field("Purchase Price (₹)","pr-pp",f.pp,"380",'inputmode="decimal"')}
    </div>
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
      ${field("Stock","pr-stock",f.stock,"0",'inputmode="decimal"')}
      <div class="field"><label for="${fid("pr-unit")}">Unit</label><select id="${fid("pr-unit")}" data-fid="pr-unit">${["pc","packet","bag","bottle","kg","litre","box"].map(u=>`<option ${f.unit===u?"selected":""}>${u}</option>`).join("")}</select></div>
    </div>
    ${field("Low stock threshold","pr-threshold",f.threshold??10,"10",'inputmode="decimal"')}
    ${field("HSN / SKU (Optional)","pr-sku",f.sku||"","")}
    <button class="btn-primary" data-act="product-save">${icon("check",20)} ${f.id?"Save changes":"Add product"}</button>
    ${f.id?`<div style="height:10px"></div><button class="btn-ghost" data-act="product-delete" data-id="${f.id}" style="color:var(--danger)">${icon("trash-2",18)} Delete product</button>`:""}
  </div>`;
}
function scrLowStock(){
  const low = PRODUCTS.filter(p=>p.stock<p.threshold);
  return topbar("Low Stock","Reorder before you run out") + `<div class="pad">
    <div class="stack">${low.map(p=>listRow([icon("triangle-alert",20),"av-3"],p.name,`${p.stock} ${p.unit} left · reorder at ${p.threshold} · ${fmtINR(p.price)}/${p.unit}`,`<b>Reorder</b>`,"goto-type")).join("")||empty("package-check","All stocked up","Nothing is below its reorder level.")}</div>
    <div style="height:14px"></div>
    <button class="btn-primary" data-act="goto-type">${icon("plus",20)} Create purchase order</button>
  </div>`;
}

/* ---------- Reports / books ---------- */
function waveHTML(seed){
  let bars="",peak=0,peakH=0;
  for(let i=0;i<30;i++){
    const h=Math.round(18+42*Math.abs(Math.sin(seed+i*0.7))+((i*13+seed*7)%17));
    if(h>peakH){peakH=h;peak=i;}
    bars+=`<i style="height:${h}px;opacity:${(0.55+0.45*(h/75)).toFixed(2)}"></i>`;
  }
  return `<div class="wave" style="height:${[88,112,96][seed%3]}px">${bars}<span class="pin" style="left:${(peak+0.5)/30*100}%;bottom:${peakH}px"></span></div>`;
}
function scrReports(){
  const cats=["All Reports","Financials","Operations","Others"];
  const list=REPORTS.filter(r=>S.reportCat==="All Reports"||!S.reportCat||r[3]===S.reportCat);
  return topbar("Reports") + `<div class="pad">
    <div class="rep-seg">${cats.map(c=>`<button class="${(S.reportCat||"All Reports")===c?"on":""}" data-act="rep-cat" data-c="${c}">${c}</button>`).join("")}</div>
    <div style="height:16px"></div>
    <div class="rep-grid">${list.map((r,i)=>`
      <button class="rep-card" data-act="goto" data-to="${r[5]}" data-title="${r[6]||r[1]}">
        <span class="r-cat">${r[3].toUpperCase()}</span>
        <span class="r-title">${r[1]}</span>
        <span class="r-fig">${r[4]}</span>
        <span class="r-desc">${r[2]}</span>
        ${waveHTML(i+1)}
        <span class="r-div"></span>
        <span class="rep-viewrow">View Report ${icon("chevron-right",16)}</span>
        <span class="rep-viewpill">VIEW REPORT</span>
      </button>`).join("")}</div>
  </div>`;
}
const genericBook = (title,sub,ic,rows,total) => topbar(title)+`<div class="pad">
  <div class="card" style="text-align:center"><div class="tiny">TOTAL</div>
  <div style="font-family:Manrope;font-size:26px;font-weight:800" class="num">${total}</div></div>
  <div style="height:14px"></div><div class="stack">
  ${rows.map(r=>listRow([icon(ic,20),"av-2"],r[0],r[1],`<b>${r[2]}</b>`)).join("")}</div></div>`;
const EXPENSES=[{title:"Rent",meta:"Shop rent · 01/12/2026",amt:15000,cat:"Rent"},{title:"Electricity bill",meta:"Utilities · 10/12/2026",amt:2340,cat:"Utilities"},{title:"Stationery",meta:"Office · 15/12/2026",amt:350,cat:"Office"}];
const INCOMES=[{title:"Bank interest",meta:"HDFC · 05/12/2026",amt:1240,cat:"Interest"},{title:"Old stock sale",meta:"Counter sale · 18/12/2026",amt:3500,cat:"Other"}];
function scrExpInc(kind){
  const isExp=kind==="expenses", data=isExp?EXPENSES:INCOMES;
  const total=data.reduce((a,x)=>a+x.amt,0);
  return topbar(isExp?"Expenses":"Incomes","",isExp?"exp-new":"inc-new") + `<div class="pad">
    <div class="card" style="text-align:center"><div class="tiny">TOTAL · FY 2026–27</div>
    <div style="font-family:Manrope;font-size:26px;font-weight:800" class="num">${fmtINR(total)}</div></div>
    <div style="height:14px"></div>
    <div class="stack">${data.map(x=>listRow([icon(isExp?"receipt":"coins",20),"av-2"],x.title,`${x.cat} · ${x.meta}`,`<b>${fmtINR(x.amt)}</b>`)).join("")}</div>
    <div style="height:14px"></div>
    <button class="btn-dark" data-act="${isExp?"exp-new":"inc-new"}">${icon("plus",19)} ${isExp?"Add Expense":"Add Income"}</button>
  </div>`;
}
function scrExpForm(kind){
  const isExp=kind==="expenses";
  const f=S.expForm||(S.expForm={date:"25/12/2026",cat:"",desc:"",amt:"",ref:""});
  const cats=isExp?["Rent","Utilities","Office","Transport","Other","Choose Category"]:["Interest","Other","Rental","Choose Category"];
  return topbar(isExp?"Add Expense":"Add Income") + `<div class="pad">
    ${field("Date","ex-date",f.date??"25/12/2026")}
    <div class="field"><label for="${fid("ex-cat")}">Category</label>
      <select id="${fid("ex-cat")}" data-fid="ex-cat">${cats.map(c=>`<option ${(f.cat||cats[0])===c?"selected":""}>${c}</option>`).join("")}</select></div>
    ${field(isExp?"Description":"Description","ex-desc",f.desc??"","")}
    ${field("Amount","ex-amt",f.amt??"","0.00",'inputmode="decimal"')}
    <div class="field"><label>Payment Mode</label>
      <div class="chiprow">${["Cash","Bank","UPI","Cheque"].map(m=>`<button class="chip ${(S.expMode||"Cash")===m?"on":""}" data-act="exp-mode" data-m="${m}">${m}</button>`).join("")}</div></div>
    ${field("Reference No","ex-ref",f.ref??"","Optional")}
    <div class="upload-box" style="margin-bottom:16px">${icon("image-plus",24)}<div class="small" style="margin-top:6px;font-weight:600">Upload Receipt</div><div class="tiny">Attach a bill photo (demo)</div></div>
    <button class="btn-primary" data-act="exp-save" data-k="${kind}">${icon("check",20)} ${isExp?"Save Expense":"Save Income"}</button>
  </div>`;
}
function scrLedgerBooks(){
  const groups=[
    ["Capital Account",[["Owner Capital","₹2,29,250.00 Cr"]]],
    ["Current Assets",[["Cash-in-Hand","₹18,450.00 Dr"],["Receivables","₹25,700.00 Dr"],["Stock-in-Hand","₹1,42,750.00 Dr"]]],
    ["Bank Accounts",[["HDFC Current Account","₹92,300.00 Dr"]]],
    ["Current Liabilities",[["Payables","₹83,200.00 Cr"]]],
    ["Fixed Assets",[["Furniture & Fixtures","₹45,000.00 Dr"]]],
  ];
  return topbar("Chart of Accounts","","ledger-new") + `<div class="pad" style="display:flex;flex-direction:column;gap:20px">
    ${groups.map(g=>`<div><div class="form-sec-title" style="margin-top:0">${g[0]}</div>
      <div class="group-card">${g[1].map(a=>`
        <button class="plain-row" data-act="ledger-detail" data-title="${a[0]}" data-sub="${g[0]}" data-total="${a[1]}">
          <span class="circle-ic wash">${icon("book-open",19)}</span>
          <span class="grow"><b>${a[0]}</b></span>
          <b class="num" style="font-size:14px">${a[1]}</b>
        </button>`).join("")}</div></div>`).join("")}
    <button class="btn-dark" data-act="ledger-new">${icon("plus",19)} Add Ledger Account</button>
  </div>`;
}
function scrLedgerDetail(s){
  return topbar(s.title||"Ledger",s.sub||"") + `<div class="pad">
    <div class="card"><div class="tiny">BALANCE</div><div style="font-family:Manrope;font-size:26px;font-weight:800" class="num">${s.total||"—"}</div></div>
    <div style="height:14px"></div>
    <div class="group-card"><table class="mini"><tr><th>Date</th><th>Particulars</th><th class="r">Balance</th></tr>
    ${LEDGER_ROWS.map(r=>`<tr><td>${r[0]}</td><td>${r[1]}<br><span class="tiny">${r[2]}</span></td><td class="r"><b>${r[3]}</b></td></tr>`).join("")}</table></div>
  </div>`;
}
const BANK_TX = [
  {tab:"cash",title:"Receipt REC-0091",meta:"Aisha Boutique · 23/12/2026",amt:7250,inn:true},
  {tab:"cash",title:"Petty Cash",meta:"Stationery · 22/12/2026",amt:-350,inn:false},
  {tab:"bank",title:"Payment PAY-0440",meta:"Metro Wholesale · 21/12/2026",amt:-20000,inn:false},
  {tab:"bank",title:"Sale INV-1042",meta:"Sharma General Store · 24/12/2026",amt:12480,inn:true},
];
function scrBankCash(){
  const cash = S.bankTab==="cash";
  const rows = BANK_TX.filter(t=>t.tab===S.bankTab);
  return topbar("Bank & Cash Register","","bank-new") + `<div class="pad">
    <div class="kpi-grid" style="margin-top:2px">
      <button class="kpi" data-act="bank-tab" data-t="cash"><span class="k-label">${icon("banknote",16)} Cash Account</span><div class="k-val">₹18,450.00</div><div class="k-sub">in hand</div></button>
      <button class="kpi" data-act="bank-tab" data-t="bank"><span class="k-label">${icon("landmark",16)} Bank &amp; Online</span><div class="k-val">₹92,300.00</div><div class="k-sub">HDFC ··4821</div></button>
    </div>
    <div style="height:14px"></div>
    <div class="segmented"><button class="${cash?"on":""}" data-act="bank-tab" data-t="cash">Cash</button><button class="${!cash?"on":""}" data-act="bank-tab" data-t="bank">Bank</button></div>
    ${secHead(cash?"Recent Cash Movements":"Bank & Online Transactions")}
    ${rows.length?`<div class="stack">${rows.map(t=>listRow([icon(t.inn?"arrow-down-to-line":"arrow-up-from-line",19),"av-2"],t.title,t.meta,`<b style="color:${t.inn?"var(--success-deep)":"var(--danger)"}">${t.inn?"+ ":"− "}${fmtINR(Math.abs(t.amt))}</b>`)).join("")}</div>`
      :`<div class="card compact" style="text-align:center;color:var(--secondary);font-size:13px">No transactions logged in this tab yet</div>`}
    <div style="height:14px"></div>
    <button class="btn-dark" data-act="bank-new">${icon("plus",19)} Add Transaction</button>
  </div>`;
}
function scrBankForm(){
  const kind=S.bankKind||"RECEIPT";
  const f=S.bankForm||(S.bankForm={amt:"",date:"25/12/2026",party:"None (Direct Transaction)",cheque:"",bank:"",memo:""});
  return topbar("Add Transaction") + `<div class="pad">
    <div class="segmented"><button class="${kind==="RECEIPT"?"on":""}" data-act="bank-kind" data-k="RECEIPT">Money In (Receipt)</button><button class="${kind==="PAYMENT"?"on":""}" data-act="bank-kind" data-k="PAYMENT">Money Out (Payment)</button></div>
    <div style="height:16px"></div>
    ${field("Transaction Amount","bk-amt",f.amt??"","0.00",'inputmode="decimal"')}
    ${field("Date (DD/MM/YYYY)","bk-date",f.date??"25/12/2026")}
    <div class="field"><label for="${fid("bk-party")}">Linked Party Account</label>
      <select id="${fid("bk-party")}" data-fid="bk-party"><option ${!f.party||f.party==="None (Direct Transaction)"?"selected":""}>None (Direct Transaction)</option>${PARTIES.map(p=>`<option ${f.party===p.name?"selected":""}>${esc(p.name)}</option>`).join("")}</select></div>
    <div class="field"><label>Payment Method</label>
      <div class="chiprow">${["Cash","UPI","Cheque","Bank"].map(m=>`<button class="chip ${(S.bankMode||"Cash")===m?"on":""}" data-act="bank-mode" data-m="${m}">${m}</button>`).join("")}</div></div>
    ${field("Cheque / draft Number","bk-cheque",f.cheque??"","Optional")}
    ${field("Cleared Bank Name","bk-bank",f.bank??"","Optional")}
    <div class="field"><label for="${fid("bk-memo")}">Memo Narration</label><input id="${fid("bk-memo")}" data-fid="bk-memo" value="${esc(f.memo??"")}" placeholder="Optional"></div>
    <button class="btn-primary" data-act="bank-save">${icon("check",20)} Commit Transaction</button>
  </div>`;
}

function scrReportDetail(title){
  const tbl=(heads,rows,rcol)=>`<div class="group-card"><table class="mini"><tr>${heads.map((h,i)=>`<th class="${i===rcol?"r":""}">${h}</th>`).join("")}</tr>${rows.map(r=>`<tr>${r.map((c,i)=>`<td class="${i===rcol?"r num":""}">${i===0?`<b>${c}</b>`:c}</td>`).join("")}</tr>`).join("")}</table></div>`;
  let body="";
  if(title.includes("Trial")){
    body=tbl(["Account","Debit","Credit"],[["Cash Account","₹18,450.00",""],["Bank & UPI","","₹92,300.00"],["Sales","","₹2,84,500.00"],["Purchase","₹1,96,200.00",""],["Receivables","₹25,700.00",""],["Payables","","₹83,200.00"],["<b>Total</b>","₹2,39,850.00","₹3,60,000.00"]],2)
      +`<p class="tiny" style="margin-top:10px">Debits and credits should match when all entries are posted (demo figures).</p>`;
  } else if(title.includes("Profit")||title.includes("Trading")){
    body=tbl(["Particulars","Amount"],[["Sales revenue","₹2,84,500.00"],["Less: Purchases","− ₹1,96,200.00"],["Gross Profit","₹88,300.00"],["Less: Indirect expenses","− ₹17,690.00"],["<b>Net Profit</b>","₹70,610.00"]],1);
  } else if(title.includes("Balance")){
    body=`<div style="display:grid;grid-template-columns:1fr 1fr;gap:16px">
      <div><div class="form-sec-title" style="padding:0">LIABILITIES</div>${tbl(["Head","Amount"],[["Payables","₹83,200.00"],["Capital","₹2,29,250.00"],["<b>Total</b>","₹3,12,450.00"]],1)}</div>
      <div><div class="form-sec-title" style="padding:0">ASSETS</div>${tbl(["Head","Amount"],[["Cash","₹18,450.00"],["Bank","₹92,300.00"],["Receivables","₹25,700.00"],["Stock","₹1,42,750.00"],["<b>Total</b>","₹3,12,450.00"]],1)}</div></div>`;
  } else if(title.includes("GST")){
    body=tbl(["Particulars","Amount"],[["Output tax (sales)","₹41,180.00"],["Less: Input tax credit","− ₹10,000.00"],["<b>Net GST payable</b>","₹31,180.00"]],1)
      +`<p class="tiny" style="margin-top:10px">Summary view only — figures are preset demo values; no tax is calculated in this preview.</p>`;
  } else if(title.includes("Receivables")){
    body=tbl(["Party","Amount"],PARTIES.filter(p=>p.dr&&p.bal).map(p=>[esc(p.name),`<b>${fmtINR(p.bal)}</b>`]).concat([["<b>Total</b>",`<b>${fmtINR(25700)}</b>`]]),1);
  } else if(title.includes("Payables")){
    body=tbl(["Party","Amount"],PARTIES.filter(p=>!p.dr&&p.bal).map(p=>[esc(p.name),`<b>${fmtINR(p.bal)}</b>`]).concat([["<b>Total</b>",`<b>${fmtINR(83200)}</b>`]]),1);
  } else {
    body=tbl(["Head","Amount"],[["Total sales","₹2,84,500.00"],["Total purchase","₹1,96,200.00"],["Received","₹2,10,000.00"],["Paid","₹1,45,000.00"]],1);
  }
  return topbar(title,"FY 2026–27") + `<div class="pad">${body}</div>`;
}

/* ---------- Quick Sale (counter) ---------- */
function scrCounterSale(){
  const entries = Object.entries(S.cart).filter(([,q])=>q>0);
  const count = entries.reduce((a,[,q])=>a+q,0);
  const total = entries.reduce((a,[id,q])=>a+PRODUCTS.find(p=>p.id===id).price*q,0);
  const walkIn = S.walkIn!==false;
  return `<div class="topbar"><button class="icon-btn" data-act="back" aria-label="Back">${icon("arrow-left",22)}</button>
    <div class="grow"><h2>Express Counter Billing</h2></div>
    ${entries.length?`<button class="chip" data-act="cart-clear">${icon("x",14)} Clear Cart (${count})</button>`:""}</div>
  <div class="pad">
    <div class="card compact">
      <div style="display:flex;align-items:center;justify-content:space-between">
        <span style="display:flex;align-items:center;gap:8px;font-weight:600;font-size:13px;color:var(--lime800)">${icon("user",20)} ${walkIn?"Walk-in Customer":"Select Customer / Party"}</span>
        <button class="switch ${walkIn?"on":""}" data-act="walkin-toggle" aria-label="Walk-in customer"></button>
      </div>
      ${walkIn?"":`<div class="field" style="margin:12px 0 0"><select id="${fid("bill-party")}" data-fid="bill-party">${PARTIES.filter(p=>p.type==="Customer").map(p=>`<option ${(S.billParty||"")===p.name?"selected":""}>${esc(p.name)}</option>`).join("")}</select></div>`}
    </div>
    <div class="pos-grid" style="margin-top:16px">${PRODUCTS.map(p=>{const q=S.cart[p.id]||0;return `
      <button class="pos-item" data-act="cart-add" data-id="${p.id}"><b>${esc(p.name)}</b><span class="p">${fmtINR(p.price)}</span>
      <div class="tiny">Stock ${p.stock}${q?` · in cart ×${q}`:""}</div></button>`;}).join("")}</div>

    <div class="sec-head"><h3 class="sec">Current Cart</h3></div>
    ${entries.length?`<div class="stack">${entries.map(([id,q])=>{const p=PRODUCTS.find(x=>x.id===id);return `
      <div class="row-card"><span class="grow"><b>${esc(p.name)}</b><span>${fmtINR(p.price)} × ${q}</span></span>
      <span class="stepper"><button data-act="cart-dec" data-id="${id}" aria-label="Decrease">${icon("minus",16)}</button><input value="${q}" data-cart-qty="${id}" aria-label="Quantity"><button data-act="cart-add" data-id="${id}" aria-label="Increase">${icon("plus",16)}</button></span>
      <b class="num">${fmtINR(p.price*q)}</b></div>`;}).join("")}</div>`
    :`<div class="card compact" style="text-align:center;color:var(--tertiary);font-size:13px">Please add items to cart</div>`}

    <div class="field" style="margin-top:16px"><label>Payment</label>
      <div class="segmented">${["Cash","UPI QR","Bank/Card"].map(m=>`<button class="${(S.billMode||"Cash")===m?"on":""}" data-act="bill-mode" data-m="${m}">${m}</button>`).join("")}</div></div>

    <div class="card compact" style="background:var(--lime100);border-color:var(--border);margin-top:4px">
      <div class="tiny" style="font-weight:700;letter-spacing:.06em;color:var(--lime900)">NET PAYABLE TOTAL</div>
      <div class="num" style="font-family:Manrope;font-size:26px;font-weight:800;color:var(--ink)">${fmtINR(total)}</div>
    </div>
    <div style="height:12px"></div>
    <button class="btn-primary" data-act="gen-bill" ${entries.length?"":"disabled style='opacity:.4'"}>GENERATE BILL</button>
  </div>`;
}

/* ---------- Voucher creation ---------- */
const typeTilesHTML = q => {
  const list = TYPES.filter(t=>!q||(t[1]+" "+t[2]+" "+t[0]).toLowerCase().includes(q.toLowerCase()));
  if(!list.length) return `<div style="text-align:center;color:var(--tertiary);font-size:13px;padding-top:32px">No matching voucher types found</div>`;
  return `<div class="type-grid">${list.map(t=>`<button class="type-tile" data-act="pick-type" data-t="${t[0]}"><span class="tic">${icon(t[3],24)}</span><b>${t[1]}</b></button>`).join("")}</div>`;
};
function scrTypePicker(){
  return topbar("Create new entries") + `<div class="pad">
    <div id="${fid("tp-search")}">${searchField("q-types","Search voucher types...",S.qTypes||"")}</div>
    <div style="height:16px"></div>
    <div id="${fid("tp-grid")}">${typeTilesHTML(S.qTypes||"")}</div>
  </div>`;
}
function newDraft(type){
  const pre={SALE:"INV",PURCHASE:"PUR",RECEIPT:"REC",PAYMENT:"PAY",QUOTATION:"QT",SALES_ORDER:"SO",PROFORMA:"PRO",DELIVERY_CHALLAN:"CH",CREDIT_NOTE:"CN",DEBIT_NOTE:"DN",INCOME:"INC",EXPENSE:"EXP",PURCHASE_ORDER:"PO",GOODS_RECEIPT_NOTE:"GRN",PETTY_CASH:"PC",JOURNAL:"JV"}[type||"SALE"]||"VCH";
  const first=PRODUCTS[0];
  return {type:type||"SALE", step:1, no:pre+"-"+(1043+VOUCHERS.length), party:PARTIES[0]?.id||"", date:"25/12/2026", mode:"Cash", narration:"", items:first?[{pid:first.id,qty:1,price:first.price}]:[]};
}
const syncDraft = (root=document) => { const d=S.draft; if(!d)return; d.date=byFid("d-date",root)?.value??d.date; d.no=byFid("d-no",root)?.value??d.no; d.party=byFid("d-party",root)?.value??d.party; d.narration=byFid("d-narration",root)?.value??d.narration; };
function scrVoucherForm(){
  const d=S.draft, t=TYPES.find(x=>x[0]===d.type)||TYPES[4];
  const total=d.items.reduce((a,i)=>a+i.qty*i.price,0);
  const steps=`<div style="display:flex;gap:6px;margin:4px 0 18px">${[1,2,3].map(i=>`<i style="flex:1;height:5px;border-radius:3px;background:${i<=d.step?"var(--lime500)":"var(--border)"}"></i>`).join("")}</div>`;
  const head = topbar(t[1]) + `<div class="pad" style="padding-top:4px">${steps}`;
  if(d.step===1){
    return head + `
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px">
      ${field("Voucher No.","d-no",d.no,"e.g. INV-00143")}
      ${field("Date","d-date",d.date,"25/12/2026")}
    </div>
    <div class="field"><label for="${fid("d-party")}">Party</label>
      <select id="${fid("d-party")}" data-fid="d-party">${PARTIES.map(p=>`<option value="${p.id}" ${d.party===p.id?"selected":""}>${esc(p.name)}</option>`).join("")}</select></div>
    <p class="tiny">New party? Add it from the Parties tab first (demo data).</p>
    <div class="sticky-bottom" style="margin:12px -20px -28px"><button class="btn-dark" data-act="vstep-next">Continue</button></div>
  </div>`;
  }
  return head + `
    ${secHead("Items")}
    <div class="stack">${d.items.length?d.items.map((it,idx)=>{const p=PRODUCTS.find(x=>x.id===it.pid);if(!p)return "";return `
      <div class="row-card"><span class="grow"><b>${esc(p.name)}</b><span>${esc(p.unit)}</span></span>
      <span class="stepper"><button data-act="item-dec" data-i="${idx}" aria-label="Decrease">${icon("minus",16)}</button><input value="${it.qty}" data-item-qty="${idx}" aria-label="Quantity"><button data-act="item-inc" data-i="${idx}" aria-label="Increase">${icon("plus",16)}</button></span>
      <span style="display:flex;align-items:center;gap:2px"><span class="muted small">₹</span><input value="${it.price}" data-item-price="${idx}" style="width:64px;height:44px;border:1px solid var(--border-strong);border-radius:12px;padding:0 10px;text-align:right;font-variant-numeric:tabular-nums" aria-label="Unit price"></span>
      <b class="num">${fmtINR(it.price*it.qty)}</b></div>`;}).join(""):`<div class="card compact" style="text-align:center;color:var(--tertiary);font-size:13px">No items added yet</div>`}</div>
    <div style="height:12px"></div>
    <button class="btn-dark" data-act="item-add-toggle">${icon("plus",19)} Add Item</button>
    ${S.showAddItem?`<div style="height:12px"></div><label class="tiny" style="font-weight:700">PRODUCTS</label>
    <div class="chiprow" style="margin-top:8px">${PRODUCTS.filter(p=>!d.items.some(i=>i.pid===p.id)).map(p=>`<button class="chip" data-act="item-add" data-id="${p.id}">${icon("plus",14)} ${esc(p.name)}</button>`).join("")||'<span class="small muted">All products added</span>'}</div>`:""}
    <div style="height:16px"></div>
    <div class="field"><label>Payment Mode</label>
      <div class="chiprow">${["Cash","UPI","Card","Cheque","Credit"].map(m=>`<button class="chip ${d.mode===m?"on":""}" data-act="draft-mode" data-m="${m}">${m}</button>`).join("")}</div></div>
    <div class="field"><label for="${fid("d-narration")}">Narration</label><input id="${fid("d-narration")}" data-fid="d-narration" value="${esc(d.narration||"")}" placeholder="Optional note"></div>
    <div style="height:8px"></div>
    <div class="sticky-bottom" style="margin:0 -20px -28px;display:flex;gap:10px;align-items:center">
      <div class="grow"><span class="tiny">NET TOTAL</span><div class="num" style="font-family:Manrope;font-size:20px;font-weight:800">${fmtINR(total)}</div></div>
      <button class="btn-dark" style="width:auto;padding:0 30px" data-act="item-back">Back</button>
      <button class="btn-dark" style="width:auto;padding:0 30px" data-act="review">Review</button>
    </div>
  </div>`;
}
function scrVoucherPreview(){
  const d=S.draft, t=TYPES.find(x=>x[0]===d.type), p=PARTIES.find(x=>x.id===d.party);
  const total=d.items.reduce((a,i)=>a+i.qty*i.price,0);
  const fake={label:t[1],party:p?p.name:"—",date:d.date,no:d.no||"Draft",amt:total,items:d.items};
  const steps=`<div style="display:flex;gap:6px;margin:4px 0 18px">${[1,2,3].map(i=>`<i style="flex:1;height:5px;border-radius:3px;background:var(--lime500)"></i>`).join("")}</div>`;
  return topbar("Review") + `<div class="pad" style="padding-top:4px">${steps}
    ${ticketHTML(fake)}
    <div style="height:14px"></div>
    <div class="group-card" style="padding:4px 16px">
      <div style="display:flex;justify-content:space-between;padding:12px 0;border-bottom:1px solid var(--divider)"><span class="muted">Sub Total</span><b class="num">${fmtINR(total)}</b></div>
      <div style="display:flex;justify-content:space-between;padding:12px 0;font-size:16px"><b>Net Total</b><b class="num">${fmtINR(total)}</b></div>
    </div>
    <div style="height:14px"></div>
    <div class="btn-row" style="max-width:540px;margin:0 auto">
      <button class="btn-ghost" data-act="preview-back">${icon("arrow-left",18)} Back</button>
      <button class="btn-primary" data-act="save-voucher">${icon("check",19)} Post</button>
    </div>
    <div style="height:10px"></div>
    <button class="btn-ghost" style="max-width:540px;margin:0 auto" data-act="save-draft">Save Draft</button>
  </div>`;
}

/* ---------- Settings (More) + sub-screens ---------- */
const sRow = (ic,t,sub,act,to="",extra="") => `
  <button class="settings-row" data-act="${act}" data-to="${to}" ${extra}>
    <span class="ric">${icon(ic,24)}</span>
    <span class="grow"><b>${t}</b>${sub?`<span>${esc(sub)}</span>`:""}</span><span class="chev">${icon("chevron-right",20)}</span>
  </button>`;
function scrSettings(){
  return topbar("Settings") + `<div class="pad">
    <div class="card" style="padding:16px;display:flex;align-items:center;gap:16px;margin-bottom:16px">
      <span class="grow"><b style="font-family:Manrope;font-size:20px">Sharma Traders</b>
      <span style="margin-top:4px">Financial Year 2026–27</span></span>
      <span style="width:56px;height:56px;flex:0 0 56px;border-radius:50%;background:var(--lime400);color:var(--ink);display:grid;place-items:center;font-family:Manrope;font-weight:700;font-size:18px;border:1px solid var(--border)">ST</span>
    </div>
    <div class="group-card">
      ${sRow("user","Business Profile","Sharma Traders","goto","business_profile")}
      <div class="divider"></div>
      ${sRow("landmark","Bank & Tax","HDFC Bank","goto","bank_tax")}
    </div>
    <div style="height:14px"></div>
    <div class="group-card">${sRow("calendar-days","Financial Year","Financial Year 2026–27","goto","fy")}</div>
    <div style="height:14px"></div>
    <div class="group-card">
      <div class="settings-row" style="cursor:default">
        <span class="ric">${icon(S.dark?"sun":"moon",24)}</span>
        <span class="grow"><b>${S.dark?"Light Mode":"Dark Mode"}</b><span>${S.dark?"Dark theme on":"Light theme on"}</span></span>
        <button class="switch ${S.dark?"on":""}" data-act="dark" aria-label="Toggle dark mode"></button>
      </div>
      <div class="divider"></div>
      <div class="settings-row" style="cursor:default">
        <span class="ric">${icon("chart-line",24)}</span>
        <span class="grow"><b>Animations</b><span>${S.motion?"Immersive motion":"Basic fades only"}</span></span>
        <button class="switch ${S.motion?"on":""}" data-act="motion" aria-label="Toggle animations"></button>
      </div>
    </div>
    <div style="height:14px"></div>
    <div class="group-card">${sRow("database","Data Management","Backup, restore, export, import","goto","data_mgmt")}</div>
    <div style="height:14px"></div>
    <div class="group-card">${sRow("info","About Mavo","Version 0.0.01","goto","about")}</div>
    <p class="tiny" style="text-align:center;margin-top:20px">Record. Transact. Grow.</p>
  </div>`;
}
function formScreen(title,sub,fieldsHTML,saveAct="toast-saved",saveLabel="Save"){
  return topbar(title,sub)+`<div class="pad">${fieldsHTML}
    <button class="btn-primary" data-act="${saveAct}">${icon("check",20)} ${saveLabel}</button></div>`;
}
const ro = () => S.editing ? "" : "readonly";
const editToggleBtn = act => `<button class="icon-btn" data-act="${act}" aria-label="${S.editing?"Cancel":"Edit"}" style="margin-left:auto">${icon(S.editing?"x":"pencil",21)}</button>`;
function scrBusiness(){
  const addRow=(label,act)=>`<button class="add-field-row" data-act="${act}">${icon("plus",18)} ${label}</button>`;
  return `<div class="topbar"><button class="icon-btn" data-act="back" aria-label="Back">${icon("arrow-left",22)}</button>
    <div class="grow"><h2>Business Profile</h2></div>${editToggleBtn("toggle-edit")}</div>
  <div class="pad">
    <div class="form-sec-title">Basic Details</div>
    <div class="setup-card">
      ${field("Business Name","bp-name","Sharma Traders","",ro())}
      ${field("Owner / Signatory Name","bp-owner","Rakesh Sharma","",ro())}
      ${field("Phone Number","bp-phone","98765 43210","",ro())}
      ${S.bpAlt?field("Alternate Phone Number","bp-alt","","98111 22334",ro()):addRow("Add Alternate Phone Number","bp-add-alt")}
      ${S.bpEmail?field("Email Address","bp-email","hello@sharmatraders.in","",ro()):addRow("Add Email Address","bp-add-email")}
      <div class="field"><label for="bp-type">Type of Business</label>
        <select id="bp-type" ${ro()}><option>Retail</option><option>Wholesale</option><option>Manufacturing</option><option>Service</option></select></div>
      ${field("What do you sell?","bp-sell","Kirana & general items","",ro())}
    </div>

    <div class="form-sec-title">Address</div>
    <div class="setup-card">
      ${field("Address (Street / Area)","bp-addr","12, Market Road","",ro())}
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
        ${field("PIN Code (6-digit)","bp-pin","302001","302001",ro())}
        ${field("City / District","bp-city","Jaipur","",ro())}
      </div>
      <div class="field"><label for="bp-state">State</label>
        <select id="bp-state" ${ro()}><option>Rajasthan (08)</option><option>Gujarat (24)</option><option>Maharashtra (27)</option><option>West Bengal (19)</option></select></div>
    </div>

    <div class="form-sec-title">Business Logo &amp; Signature</div>
    <div class="setup-card">
      <div style="display:flex;gap:12px">
        <div class="upload-box">${icon("image-plus",26)}<div class="small" style="margin-top:8px;font-weight:600">Business Logo</div><div class="tiny">Tap to add (demo)</div></div>
        <div class="upload-box">${icon("pen-line",26)}<div class="small" style="margin-top:8px;font-weight:600">Signature</div><div class="tiny">Tap to add (demo)</div></div>
      </div>
    </div>

    <div class="form-sec-title">Terms &amp; Conditions</div>
    <div class="setup-card">
      <div class="field"><label for="bp-terms">Terms &amp; Conditions / Declaration</label>
      <textarea id="bp-terms" rows="3" ${ro()}>Goods once sold will not be taken back. Payment due within 15 days.</textarea></div>
    </div>
    ${S.editing?`<button class="btn-primary" style="height:48px;margin-top:8px" data-act="toast-saved">Save Changes</button>`:""}
  </div>`;
}
function scrBankTax(){
  const F=(l,id,v,ph="")=>field(l,id,v,ph,ro());
  const addRow=(label,act)=>`<button class="add-field-row" data-act="${act}">${icon("plus",18)} ${label}</button>`;
  const collapse=(title,key,body)=>`
    <div class="setup-card">
      <button class="collapse-head" data-act="collapse" data-k="${key}"><b>${title}</b>${icon(S[key]===false?"plus":"minus",20)}</button>
      ${S[key]===false?"":body}
    </div>`;
  return `<div class="topbar"><button class="icon-btn" data-act="back" aria-label="Back">${icon("arrow-left",22)}</button>
    <div class="grow"><h2>Bank &amp; Tax Details</h2></div>${editToggleBtn("toggle-edit")}</div>
  <div class="pad">
    ${collapse("Bank Details","bankOpen",`
      ${F("Bank Name","bt-bank","HDFC Bank")}
      ${F("Account Number","bt-acc","50200012344821")}
      ${F("IFSC Code","bt-ifsc","HDFC0001234")}
      ${S.btBranch?F("Branch Name","bt-branch","Jaipur Main"):addRow("Add Branch Name","bt-add-branch")}
      ${S.btUpi?F("UPI ID","bt-upi","sharmatraders@hdfcbank"):addRow("Add UPI ID","bt-add-upi")}
    `)}
    ${collapse("Tax Details","taxOpen",`
      ${F("GSTIN","bt-gstin","08AAKCS1234F1Z5","15-digit GSTIN")}
      ${F("PAN","bt-pan","AAKCS1234F")}
    `)}
    ${S.editing?`<button class="btn-primary" style="height:48px;margin-top:8px" data-act="toast-saved">Save Changes</button>`:""}
  </div>`;
}
function scrFY(){
  return topbar("Financial Year","Current financial year") + `<div class="pad">
    <div class="group-card">
      ${sRow("calendar-days","Financial Year 2026–27","Current · 1 Apr 2026 – 31 Mar 2027","toast-fy-on")}
      <div class="divider"></div>
      ${sRow("calendar","Financial Year 2025–26","Closed · view history","toast-fy-hist")}
    </div>
    ${secHead("Financial History")}
    <div class="group-card"><table class="mini"><tr><th>Year</th><th class="r">Sales</th><th class="r">Purchase</th></tr>
      <tr><td>2026–27</td><td class="r">₹2,84,500.00</td><td class="r">₹1,96,200.00</td></tr>
      <tr><td>2025–26</td><td class="r">₹31,42,000.00</td><td class="r">₹22,10,500.00</td></tr>
    </table></div>
  </div>`;
}
function scrDataMgmt(){
  return topbar("Data Management","Your books stay on this device") + `<div class="pad">
    <div class="group-card">
      ${sRow("download","Backup now","Database backup (.zip), Excel or CSV copy","toast-backup")}
      <div class="divider"></div>
      ${sRow("upload","Restore from backup","Overwrites current data","toast-restore")}
      <div class="divider"></div>
      ${sRow("file-spreadsheet","Export as CSV / Excel","Vouchers, parties, stock, ledgers","toast-export")}
      <div class="divider"></div>
      ${sRow("file-up","Import from CSV / Excel","Adds records, merging duplicates","toast-import")}
      <div class="divider"></div>
      ${sRow("bug","Export crash logs","0 local crash log(s) saved","toast-crash")}
    </div>
    <div class="card compact" style="margin-top:14px">${icon("shield",20)} <b>Keep backups safe.</b>
      <div class="small muted">Backups contain financial and customer records. In this demo nothing is created or transferred.</div></div>
  </div>`;
}
function scrAbout(){
  return topbar("About Mavo") + `<div class="pad" style="text-align:center">
    <img src="assets/logo/mavo-mark.svg" alt="Mavo" style="width:80px;height:80px;margin:18px auto 10px;border-radius:20px;display:block">
    <h3 style="margin:0;font-size:20px">Mavo</h3>
    <p class="muted small">Version 0.0.01<br>Simple business software for Indian sellers.<br>Record. Transact. Grow.</p>
    <div style="height:8px"></div>
    <div class="group-card" style="text-align:left">
      ${sRow("scroll-text","Terms & Conditions","","goto","legal")}
      <div class="divider"></div>
      ${sRow("shield","Privacy Policy","","goto","legal")}
      <div class="divider"></div>
      ${sRow("history","Change Log","","goto","changelog")}
    </div>
  </div>`;
}
function scrLegal(){
  return topbar("Legal","Demo text") + `<div class="pad"><div class="card compact">
    <p class="small">This is a visual preview of the Mavo app using sample data. No real business, customer or financial information is used, collected or sent anywhere.</p>
    <p class="small muted">In the real app this screen shows the full terms / privacy policy.</p></div></div>`;
}
function scrChangelog(){
  return topbar("Change Log") + `<div class="pad"><div class="stack">
    ${[["0.0.01","First preview build","Home dashboard, vouchers, parties, products, reports and settings — rebuilt in HTML/CSS for tap-through demos."]].map(c=>`<div class="card compact"><b>${c[0]} — ${c[1]}</b><p class="small muted" style="margin:6px 0 0">${c[2]}</p></div>`).join("")}
  </div></div>`;
}
function scrLock(){
  const pin=S._pin||"";
  return `<div class="pad splash">
    <img src="assets/logo/mavo-mark.svg" alt="Mavo" style="width:72px;height:72px;border-radius:18px">
    <div class="pin-dots">${[0,1,2,3].map(i=>`<i class="${i<pin.length?"fill":""}"></i>`).join("")}</div>
    <p class="small muted">Enter PIN (any 4 digits unlock this demo)</p>
    <div class="pinpad">${"123456789".split("").map(d=>`<button data-act="pin" data-d="${d}">${d}</button>`).join("")}
      <span></span><button data-act="pin" data-d="0">0</button><button data-act="pin-del" aria-label="Delete">${icon("delete",24)}</button></div>
    ${S.stack.length?`<button class="tiny" style="margin-top:16px" data-act="back">Back</button>`:""}
  </div>`;
}

/* ---------- overlays: search, sheets, dialogs ---------- */
function searchOverlayHTML(){
  if(!S.searchOpen)return "";
  const q=(S._q||"").toLowerCase();
  const vs=VOUCHERS.filter(v=>!q||(v.no+v.party+v.label).toLowerCase().includes(q)).slice(0,4);
  const ps=PARTIES.filter(p=>!q||p.name.toLowerCase().includes(q)).slice(0,3);
  const pr=PRODUCTS.filter(p=>!q||p.name.toLowerCase().includes(q)).slice(0,3);
  return `<div class="search-overlay" role="dialog" aria-label="Search">
    <button class="icon-btn" data-act="search-close" style="align-self:flex-end;margin-bottom:12px">${icon("x",22)}</button>
    <div class="search-field big">${icon("search",20)}<input id="${fid("global-search")}" data-fid="global-search" placeholder="Search vouchers, parties, products…" value="${esc(S._q||"")}" autofocus></div>
    <div class="results stack">
      ${vs.map(v=>listRow([icon("receipt-text",20),"av-2"],v.no+" · "+v.label,v.party+" · "+fmtINR(v.amt),"›","voucher",`data-id="${v.id}"`)).join("")}
      ${ps.map(p=>listRow([initials(p.name),"av-1"],p.name,`${p.type} · ${p.phone}`,"›","party",`data-id="${p.id}"`)).join("")}
      ${pr.map(p=>listRow([icon("package",20),"av-2"],p.name,fmtINR(p.price)+" / "+p.unit,"›","product-edit",`data-id="${p.id}"`)).join("")}
      ${!vs.length&&!ps.length&&!pr.length?empty("search","No results",`Nothing matches “${esc(S._q||"")}”.`):""}
    </div></div>`;
}
function sheetHTML(){
  if(!S.sheet)return "";
  const k=S.sheet.kind; let body="";
  if(k==="notifications"){
    const low=PRODUCTS.filter(p=>p.stock<p.threshold);
    body=`<h3 class="sec" style="margin-top:2px">Notifications</h3><div style="height:12px"></div><div class="stack">
      ${low.map(p=>`<button class="row-card" data-act="goto" data-to="lowstock">${icon("package",22)}<span class="grow"><b>${p.stock<=0?"Out of stock":"Low stock"}: ${esc(p.name)}</b><span>Stock ${p.stock} ${p.unit} · reorder at ${p.threshold}</span></span>${icon("chevron-right",19)}</button>`).join("")}
      <button class="row-card" data-act="goto-tab" data-to="parties">${icon("indian-rupee",22)}<span class="grow"><b>Receivables outstanding</b><span>${fmtINR(25700)} to collect</span></span>${icon("chevron-right",19)}</button>
      <button class="row-card" data-act="goto-tab" data-to="parties">${icon("indian-rupee",22)}<span class="grow"><b>Payables outstanding</b><span>${fmtINR(83200)} to pay</span></span>${icon("chevron-right",19)}</button>
    </div>`;
  }
  if(k==="product_form"){
    const f=S.productForm||{};
    body=`<h3 class="sec" style="margin-top:2px">${f.id?"Edit Product":"New Product"}</h3>
      <div class="tiny" style="margin:2px 0 14px">Product Information</div>
      ${field("Product name","pr-name",f.name,"e.g. Basmati Rice 5kg")}
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
        <div class="field"><label for="${fid("pr-unit")}">Unit</label><select id="${fid("pr-unit")}" data-fid="pr-unit">${["PCS","PKT","BAG","BOTTLE","BOX","LTR","KG"].map(u=>`<option ${f.unit===u?"selected":""}>${u}</option>`).join("")}</select></div>
        ${field("HSN code","pr-hsn",f.hsn||"","1006.30")}
      </div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
        ${field("Sale price","pr-price",f.price,"",'inputmode="decimal"')}
        ${field("Purchase price","pr-pp",f.pp,"",'inputmode="decimal"')}
      </div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
        ${field("Stock","pr-stock",f.stock,"0",'inputmode="decimal"')}
        ${field("Low stock at","pr-threshold",f.threshold??10,"10",'inputmode="decimal"')}
      </div>
      <button class="btn-primary" data-act="product-save" data-id="${f.id||""}">${icon("check",19)} ${f.id?"Save Changes":"Add Product"}</button>
      ${f.id?`<div style="height:10px"></div><button class="btn-ghost" data-act="product-delete" data-id="${f.id}" style="color:var(--danger)">${icon("trash-2",18)} Delete</button>`:""}`;
  }
  if(k==="kpi"){
    const kk=KPIS[S.sheet.i], bars=[38,55,44,70,62,84,76,95,88,66,58,92];
    const rows = kk[3]==="parties" ? PARTIES.filter(p=>p.bal).map(p=>[p.name,fmtINR(p.bal)+(p.dr?" Dr":" Cr")])
      : kk[3]==="products" ? PRODUCTS.map(p=>[p.name,fmtINR(p.price*p.stock)])
      : VOUCHERS.slice(0,4).map(v=>[v.no+" · "+v.label,fmtINR(v.amt)]);
    body=`<h3 class="sec" style="margin-top:2px">${kk[0]} analytics</h3>
      <div class="tiny">LAST 12 MONTHS · DEMO</div>
      <div class="bars">${bars.map(h=>`<i style="height:${h}%"></i>`).join("")}</div>
      <div style="font-family:Manrope;font-size:26px;font-weight:800;margin:14px 0 4px" class="num">${fmtINR(kk[1])}</div>
      <div class="dashed"></div>
      ${rows.map(r=>`<div style="display:flex;justify-content:space-between;padding:7px 0;border-bottom:1px solid var(--divider)"><span>${esc(r[0])}</span><b class="num">${r[1]}</b></div>`).join("")}
      <div style="height:14px"></div>
      <button class="btn-primary" data-act="goto" data-to="${kk[3]==="sales"||kk[3]==="purchase"||kk[3]==="margin"?"vouchers":kk[3]}">Open ${kk[0]}</button>`;
  }
  return `<div class="scrim" data-act="sheet-close"></div><div class="sheet" role="dialog"><div class="handle"></div>${body}</div>`;
}
function dialogHTML(){
  if(!S.dialog)return "";
  const d=S.dialog;
  return `<div class="scrim" data-act="dialog-close"></div><div class="dialog-card" role="alertdialog">
    <div style="width:56px;height:56px;border-radius:50%;background:var(--danger-bg);color:var(--danger);display:grid;place-items:center;margin-bottom:14px">${icon("trash-2",26)}</div>
    <h3 class="sec">${esc(d.title)}</h3>
    <p class="small muted" style="margin:8px 0 18px">${esc(d.body)}</p>
    <div class="btn-row">
      <button class="btn-ghost" data-act="dialog-close">Cancel</button>
      <button class="btn-primary" style="background:var(--ink);color:var(--paper)" data-act="dialog-confirm">Delete</button>
    </div></div>`;
}

/* ---------- router / render ---------- */
const SCREENS={dashboard:scrDashboard,vouchers:scrVouchers,parties:scrParties,settings:scrSettings,
  products:scrProducts,product_form:scrProductForm,reports:scrReports,ledger_books:scrLedgerBooks,bank_cash:scrBankCash,
  lowstock:scrLowStock,counter_sale:scrCounterSale,new_voucher:scrTypePicker,voucher_form:scrVoucherForm,
  voucher_preview:scrVoucherPreview,business_profile:scrBusiness,bank_tax:scrBankTax,fy:scrFY,data_mgmt:scrDataMgmt,
  about:scrAbout,legal:scrLegal,changelog:scrChangelog,lock:scrLock,party_form:scrPartyForm,bank_cash_form:scrBankForm};
function screenHTML(){
  const s=screen();
  if(s.name==="party_detail")return scrPartyDetail(PARTIES.find(x=>x.id===s.id)||PARTIES[0]);
  if(s.name==="voucher_detail")return scrVoucherDetail(VOUCHERS.find(x=>x.id===s.id)||VOUCHERS[0]);
  if(s.name==="invoice")return scrInvoice(VOUCHERS.find(x=>x.id===s.id)||VOUCHERS[0]);
  if(s.name==="ledger_detail")return scrLedgerDetail(s);
  if(s.name==="expenses"||s.name==="incomes")return scrExpInc(s.name);
  if(s.name==="exp_form")return scrExpForm(s.kind||"expenses");
  if(s.name==="report_detail")return scrReportDetail(s.title||"Report");
  return (SCREENS[s.name]||scrDashboard)();
}
const TABS=[["dashboard","Home","house"],["vouchers","Vouchers","receipt-text"],["parties","Parties","users"],["settings","More","settings"]];
const onTab = () => !S.stack.length;
function navHTML(){
  return `<div class="bottombar"><div class="navpill">${TABS.map(t=>`<button class="${t[0]===S.tab?"on":""}" data-act="tab" data-t="${t[0]}">${icon(t[2],20)}${t[1]}</button>`).join("")}</div><button class="search-bar-btn" data-act="search" aria-label="Search">${icon("search",24)}</button></div>`;
}
function railHTML(){
  return `<div class="rail-col"><nav class="rail" aria-label="Tablet navigation">${TABS.map(t=>`<button class="${t[0]===S.tab?"on":""}" data-act="tab" data-t="${t[0]}">${icon(t[2],26)}${t[1]}</button>`).join("")}</nav><button class="search-bar-btn" data-act="search" aria-label="Search">${icon("search",30)}</button></div>`;
}
function statusbarHTML(){
  return `<div class="statusbar"><span class="num">9:41</span><span class="sicons">${icon("signal",15)}${icon("wifi",15)}${icon("battery-full",18)}</span></div>`;
}
function deviceHTML(isTablet){
  _dp = isTablet ? "t-" : "p-";
  const topLevel = onTab() && screen().name!=="lock";
  const inner = isTablet && topLevel
    ? `<div class="shell-row">${railHTML()}<div class="app-body" data-scroll>${screenHTML()}</div></div>`
    : `<div class="app-body" data-scroll>${screenHTML()}</div>`;
  /* Shell FAB (MainActivity): phone portrait only, only on Vouchers/Parties. Tablet landscape
     uses the in-header create button instead (hdr-create, shown only on .tablet). */
  const fabAct = S.tab==="parties" ? "party-new" : S.tab==="vouchers" ? "goto-type" : screen().name==="products" ? "product-new" : "";
  const fab = !isTablet && (topLevel ? (S.tab==="vouchers"||S.tab==="parties") : screen().name==="products") && fabAct
    ? `<button class="fab" data-act="${fabAct}" aria-label="Create">${icon("plus",26)}</button>` : "";
  return `<div class="app">
    ${statusbarHTML()}${inner}
    ${!isTablet&&topLevel?navHTML():""}
    ${fab}${searchOverlayHTML()}${sheetHTML()}${dialogHTML()}
    ${S.toast?`<div class="toast">${esc(S.toast)}</div>`:""}
  </div>`;
}
function render(){
  document.body.classList.toggle("dark",S.dark);
  const dt=$("#dark-toggle"); if(dt){dt.classList.toggle("on",S.dark);dt.setAttribute("aria-pressed",S.dark);}
  const ph=$("#phone-device"), tb=$("#tablet-device");
  if(ph)ph.innerHTML=`<div class="punchhole"></div><div class="screen">${deviceHTML(false)}</div><div class="gesture"></div>`;
  if(tb)tb.innerHTML=`<div class="punchhole"></div><div class="screen">${deviceHTML(true)}</div><div class="gesture"></div>`;
  bindDevice(ph); bindDevice(tb);
  if(S._focus){
    const targetRoot = S._focusRoot && document.getElementById(S._focusRoot) || ph || document;
    const el = byFid(S._focus, targetRoot) || targetRoot.querySelector("#"+S._focus);
    if(el){el.focus();try{el.setSelectionRange(el.value.length,el.value.length);}catch(e){}}
    S._focus=null; S._focusRoot=null;
  }
}

/* ---------- actions ---------- */
function finishVoucher(isDraft){
  const d=S.draft, p=PARTIES.find(x=>x.id===d.party), t=TYPES.find(x=>x[0]===d.type);
  const amt=d.items.reduce((a,i)=>a+i.qty*i.price,0);
  const existingIdx=d.id?VOUCHERS.findIndex(x=>x.id===d.id):-1;
  const existing=existingIdx>=0?VOUCHERS[existingIdx]:null;
  const v={
    id:existing?existing.id:"v"+Date.now(),
    no:(d.no&&d.no.trim())||existing?.no||((d.type==="SALE"?"INV":d.type.slice(0,3))+"-"+(1043+VOUCHERS.length)),
    type:d.type,
    label:t?t[1]:"Voucher",
    party:p?p.name:"—",
    date:d.date,
    amt,
    status:isDraft?"Draft":(existing&&existing.status!=="Draft"?existing.status:"Unpaid"),
    items:d.items.map(i=>({...i}))
  };
  if(existingIdx>=0) VOUCHERS[existingIdx]=v;
  else VOUCHERS.unshift(v);
  S.stack=[]; S.tab="vouchers"; S.draft=null;
  if(isDraft){ render(); toast(existing?"Draft updated (demo)":"Draft saved (demo)"); }
  else { go("invoice",{id:v.id}); toast(existing?"Voucher updated (demo)":"Voucher saved (demo)"); }
}
function handle(act,el,root=document){
  const d=el.dataset;
  switch(act){
    case "tab": toTab(d.t); break;
    case "goto-tab": S.sheet=null; toTab(d.to); break;
    case "goto-vouchers": toTab("vouchers"); break;
    case "goto": S.sheet=null; go(d.to,{title:d.title||undefined}); break;
    case "goto-type": S.draft=newDraft("SALE"); go("new_voucher"); break;
    case "back": if(S.stack.length) back(); else if(S.tab!=="dashboard") toTab("dashboard"); break;
    case "search": S.searchOpen=true; S._q=""; S._focus="global-search"; S._focusRoot=root?.id||null; render(); break;
    case "search-close": S.searchOpen=false; render(); break;
    case "sheet-close": S.sheet=null; render(); break;
    case "dialog-close": S.dialog=null; render(); break;
    case "dialog-confirm": { const fn=S.dialog?.onConfirm; S.dialog=null; if(fn)fn(); break; }
    case "notifications": S.sheet={kind:"notifications"}; render(); break;
    case "kpi": S.sheet={kind:"kpi",i:+d.i}; render(); break;
    case "v-filter": S.voucherFilter=d.f; render(); break;
    case "v-cycle-filter": { const opts=["All","SALE","PURCHASE","RECEIPT","PAYMENT"]; S.vType=opts[(opts.indexOf(S.vType||"All")+1)%opts.length]; render(); break; }
    case "v-cycle-sort": S.vSort=S.vSort==="Amount"?"Date":"Amount"; render(); break;
    case "rep-cat": S.reportCat=d.c; render(); break;
    case "toggle-edit": S.editing=!S.editing; render(); break;
    case "collapse": S[d.k]=S[d.k]===false?true:false; render(); break;
    case "bp-add-alt": S.bpAlt=true; render(); break;
    case "bp-add-email": S.bpEmail=true; render(); break;
    case "bt-add-branch": S.btBranch=true; render(); break;
    case "bt-add-upi": S.btUpi=true; render(); break;
    case "party-tab": S.partyTab=d.t; render(); break;
    case "party-sum": S.partyTab=d.t; render(); break;
    case "bank-tab": S.bankTab=d.t; render(); break;
    case "bank-new": S.bankForm={amt:"",date:"25/12/2026",party:"None (Direct Transaction)",cheque:"",bank:"",memo:""}; go("bank_cash_form"); break;
    case "bank-kind": S.bankKind=d.k; render(); break;
    case "bank-mode": S.bankMode=d.m; render(); break;
    case "bank-save": { const amt=+(byFid("bk-amt",root)?.value||0); if(!amt){toast("Enter an amount greater than zero");break;}
      BANK_TX.unshift({tab:S.bankTab,title:(S.bankKind==="PAYMENT"?"Payment":"Receipt"),meta:(byFid("bk-party",root)?.value||"Direct")+" · "+(byFid("bk-date",root)?.value||""),amt:S.bankKind==="PAYMENT"?-amt:amt,inn:S.bankKind!=="PAYMENT"});
      S.bankForm=null; back(); toast("Transaction saved (demo)"); break; }
    case "exp-new": S.expForm={date:"25/12/2026",cat:"",desc:"",amt:"",ref:""}; go("exp_form",{kind:"expenses"}); break;
    case "inc-new": S.expForm={date:"25/12/2026",cat:"",desc:"",amt:"",ref:""}; go("exp_form",{kind:"incomes"}); break;
    case "exp-mode": S.expMode=d.m; render(); break;
    case "exp-save": { const amt=+(byFid("ex-amt",root)?.value||0); if(!amt){toast("Enter an amount greater than zero");break;}
      const cat=byFid("ex-cat",root)?.value||"";
      const rec={title:(byFid("ex-desc",root)?.value||"—"),meta:cat+" · "+(byFid("ex-date",root)?.value||""),amt,cat};
      (d.k==="expenses"?EXPENSES:INCOMES).unshift(rec); S.expForm=null; back(); toast(d.k==="expenses"?"Expense saved (demo)":"Income saved (demo)"); break; }
    case "ledger-new": toast("Add Ledger Account is demo-only here"); break;
    case "voucher": S.searchOpen=false; S.sheet=null; go("voucher_detail",{id:d.id}); break;
    case "party": S.searchOpen=false; go("party_detail",{id:d.id}); break;
    case "product-edit": S.searchOpen=false; S.productForm={...(PRODUCTS.find(p=>p.id===d.id)||{})}; S.sheet={kind:"product_form"}; render(); break;
    case "product": S.productForm={...(PRODUCTS.find(p=>p.id===d.id)||{})}; S.sheet={kind:"product_form"}; render(); break;
    case "product-new": S.productForm={unit:"PCS",threshold:10}; S.sheet={kind:"product_form"}; render(); break;
    case "product-save": {
      const g=id=>(byFid(id,root)?.value||"").trim();
      const rec={name:g("pr-name"),price:+g("pr-price")||0,pp:+g("pr-pp")||0,stock:+g("pr-stock")||0,unit:g("pr-unit")||"PCS",threshold:+g("pr-threshold")||0,hsn:g("pr-hsn")};
      if(!rec.name){toast("Product name is required");break;}
      if(S.productForm?.id){Object.assign(PRODUCTS.find(p=>p.id===S.productForm.id),rec);}
      else PRODUCTS.push({id:"i"+Date.now(),...rec});
      S.productForm=null; S.sheet=null; render(); toast("Product saved (demo)"); break; }
    case "product-delete": {
      const used=VOUCHERS.some(v=>(v.items||[]).some(it=>it.pid===d.id))||(S.draft?.items||[]).some(it=>it.pid===d.id);
      if(used){toast("Cannot delete: product is used in a voucher");break;}
      S.dialog={title:"Delete this product?",body:"It will be removed from your items. This can't be undone (demo).",onConfirm:()=>{const i=PRODUCTS.findIndex(p=>p.id===d.id);if(i>=0)PRODUCTS.splice(i,1);S.productForm=null;S.sheet=null;render();toast("Product deleted (demo)");}}; render(); break; }
    case "open-invoice": go("invoice",{id:d.id}); break;
    case "edit-voucher": {const v=VOUCHERS.find(x=>x.id===d.id); if(!v)break;
      const first=PRODUCTS[0];
      S.draft={id:v.id,no:v.no,type:v.type,step:1,party:(PARTIES.find(p=>p.name===v.party)||PARTIES[0])?.id||"",date:v.date,mode:"Credit",narration:v.narration||"",items:(v.items&&v.items.length?v.items:(first?[{pid:first.id,qty:1,price:first.price}]:[])).map(i=>({...i}))};
      go("voucher_form"); break;}
    case "delete-voucher": {const v=VOUCHERS.find(x=>x.id===d.id); S.dialog={title:`Delete ${v.no}?`,body:"It will be removed from your books. This can't be undone (demo).",onConfirm:()=>{VOUCHERS=VOUCHERS.filter(x=>x.id!==v.id);back();toast("Voucher deleted (demo)");}}; render(); break;}
    case "pick-type": S.draft.type=d.t; go("voucher_form"); break;
    case "draft-mode": S.draft.mode=d.m; render(); break;
    case "item-add": S.draft.items.push({pid:d.id,qty:1,price:PRODUCTS.find(p=>p.id===d.id).price}); render(); break;
    case "item-inc": S.draft.items[+d.i].qty++; render(); break;
    case "item-dec": {const i=+d.i; if(S.draft.items[i].qty>1)S.draft.items[i].qty--; else if(S.draft.items.length>1)S.draft.items.splice(i,1); render(); break;}
    case "vstep-next": syncDraft(root); if(!S.draft.no.trim()){toast("Voucher number is required");break;} S.draft.step=2; render(); break;
    case "item-back": syncDraft(root); S.draft.step=1; render(); break;
    case "item-add-toggle": S.showAddItem=!S.showAddItem; render(); break;
    case "preview-back": S.draft.step=2; back(); break;
    case "save-draft": syncDraft(root); finishVoucher(true); break;
    case "review": syncDraft(root); if(!S.draft.items.length){toast("Add at least one item");break;} S.draft.step=3; go("voucher_preview"); break;
    case "save-voucher": finishVoucher(false); break;
    case "walkin-toggle": S.walkIn=S.walkIn===false?true:false; render(); break;
    case "bill-mode": S.billMode=d.m; render(); break;
    case "cart-clear": S.cart={}; render(); break;
    case "cart-add": S.cart[d.id]=(S.cart[d.id]||0)+1; render(); break;
    case "cart-dec": S.cart[d.id]=Math.max(0,(S.cart[d.id]||0)-1); render(); break;
    case "gen-bill": {const items=Object.entries(S.cart).filter(([,q])=>q>0).map(([pid,qty])=>({pid,qty,price:PRODUCTS.find(p=>p.id===pid).price}));
      const v={id:"v"+Date.now(),no:"INV-"+(1043+VOUCHERS.length),type:"SALE",label:"Tax Invoice",party:S.walkIn===false?(byFid("bill-party",root)?.value||S.billParty||"Walk-in Customer"):"Walk-in Customer",date:"25/12/2026",amt:items.reduce((a,i)=>a+i.qty*i.price,0),status:"Unpaid",items};
      VOUCHERS.unshift(v); S.cart={}; S.stack=[]; S.tab="dashboard"; go("invoice",{id:v.id}); toast("Bill generated (demo)"); break;}
    case "party-new": S.partyForm={type:"Customer"}; go("party_form"); break;
    case "party-edit": S.partyForm={...(PARTIES.find(p=>p.id===d.id)||{})}; go("party_form"); break;
    case "party-type": S.partyForm.type=d.t; render(); break;
    case "party-save": {
      const g=id=>(byFid(id,root)?.value||"").trim();
      const name=g("pf-name");
      if(!name){toast("Party name is required");break;}
      const editId=S.partyForm.id;
      const existing=editId?PARTIES.find(p=>p.id===editId):null;
      const type=S.partyForm.type||"Customer";
      const rec={name,type,phone:g("pf-phone"),email:g("pf-email"),addr:g("pf-addr"),city:g("pf-city"),pin:g("pf-pin"),state:g("pf-state"),gstin:g("pf-gstin"),pan:g("pf-pan"),credit:g("pf-credit"),terms:g("pf-terms"),notes:g("pf-notes"),bal:+g("pf-balance")||0,dr:existing?existing.dr:(type==="Customer")};
      S.partyForm=null;
      if(existing){Object.assign(existing,rec); back(); toast("Party updated (demo)");}
      else {PARTIES.push({id:"p"+Date.now(),...rec}); S.stack=[]; S.tab="parties"; render(); toast("Party added (demo)");}
      break; }
    case "party-delete": {const p=PARTIES.find(x=>x.id===d.id); S.dialog={title:`Delete ${p.name}?`,body:"The party and its ledger will be removed. This can't be undone (demo).",onConfirm:()=>{const i=PARTIES.findIndex(x=>x.id===p.id);PARTIES.splice(i,1);back();toast("Party deleted (demo)");}}; render(); break;}
    case "ledger-detail": go("ledger_detail",{title:d.title,sub:d.sub,total:d.total}); break;
    case "dark": S.dark=!S.dark; render(); break;
    case "motion": S.motion=!S.motion; render(); break;
    case "pin": S._pin=(S._pin||"")+d.d; if(S._pin.length>=4){S._pin="";back();toast("Unlocked (demo)");}else render(); break;
    case "pin-del": S._pin=(S._pin||"").slice(0,-1); render(); break;
    case "toast-call": toast("Calling is disabled in this demo"); break;
    case "toast-mail": toast("Email is disabled in this demo"); break;
    case "zoom-in": S.zoom=Math.min(200,(S.zoom||100)+25); render(); break;
    case "zoom-out": S.zoom=Math.max(50,(S.zoom||100)-25); render(); break;
    case "toast-saveas": toast("Save As is disabled in this demo"); break;
    case "convert-voucher": {const v=VOUCHERS.find(x=>x.id===d.id); if(v){v.type="SALE"; v.label="Tax Invoice"; v.no="INV-"+(1043+VOUCHERS.length); render(); toast("Converted to Tax Invoice (demo)");} break;}
    case "toast-share": toast("Share is disabled in this demo"); break;
    case "toast-print": toast("Printing is disabled in this demo"); break;
    case "toast-saved": toast("Saved (demo)"); back(); break;
    case "toast-backup": toast("Backup is disabled in this demo"); break;
    case "toast-restore": toast("Restore is disabled in this demo"); break;
    case "toast-export": toast("Export is disabled in this demo"); break;
    case "toast-import": toast("Import is disabled in this demo"); break;
    case "toast-crash": toast("No crash logs to export (demo)"); break;
    case "toast-fy-on": toast("2026–27 is already the current year"); break;
    case "toast-fy-hist": toast("History is view-only in this demo"); break;
  }
}
function bindDevice(root){
  if(!root)return;
  const syncFieldState=(inp)=>{
    const k=inp.dataset.fid; if(!k)return;
    const v=inp.value;
    if(k.startsWith("pf-")&&S.partyForm){
      const map={"pf-name":"name","pf-phone":"phone","pf-email":"email","pf-addr":"addr","pf-city":"city","pf-pin":"pin","pf-state":"state","pf-gstin":"gstin","pf-pan":"pan","pf-credit":"credit","pf-terms":"terms","pf-balance":"bal","pf-notes":"notes"};
      if(map[k]) S.partyForm[map[k]]=v;
    } else if(k.startsWith("pr-")&&S.productForm){
      const map={"pr-name":"name","pr-price":"price","pr-pp":"pp","pr-stock":"stock","pr-unit":"unit","pr-threshold":"threshold","pr-hsn":"hsn","pr-sku":"sku"};
      if(map[k]) S.productForm[map[k]]=v;
    } else if(k.startsWith("bk-")&&S.bankForm){
      const map={"bk-amt":"amt","bk-date":"date","bk-party":"party","bk-cheque":"cheque","bk-bank":"bank","bk-memo":"memo"};
      if(map[k]) S.bankForm[map[k]]=v;
    } else if(k.startsWith("ex-")&&S.expForm){
      const map={"ex-date":"date","ex-cat":"cat","ex-desc":"desc","ex-amt":"amt","ex-ref":"ref"};
      if(map[k]) S.expForm[map[k]]=v;
    } else if(k.startsWith("d-")&&S.draft){
      const map={"d-no":"no","d-date":"date","d-party":"party","d-narration":"narration"};
      if(map[k]) S.draft[map[k]]=v;
    } else if(k==="bill-party"){
      S.billParty=v;
    }
  };
  $$("[data-act]",root).forEach(el=>el.addEventListener("click",e=>{e.preventDefault();e.stopPropagation();handle(el.dataset.act,el,root);}));
  $$("input,select,textarea",root).forEach(inp=>{
    inp.addEventListener("input",()=>{
      const k=inp.dataset.fid||inp.id;
      if(k==="global-search"){S._q=inp.value;S._focus="global-search";S._focusRoot=root?.id||null;render();return;}
      if(k==="q-vouchers"){const q=inp.value.toLowerCase();const l=byFid("v-list",root);if(l)l.innerHTML=voucherRows(VOUCHERS.filter(v=>(v.no+v.party+v.label).toLowerCase().includes(q)));return;}
      if(k==="q-products"){S.qProducts=inp.value;const q=inp.value.toLowerCase();const l=byFid("p-list",root);if(l){l.innerHTML=productRows(PRODUCTS.filter(p=>p.name.toLowerCase().includes(q)));bindDevice(l);}return;}
      if(k==="q-types"){S.qTypes=inp.value;const l=byFid("tp-grid",root);if(l){l.innerHTML=typeTilesHTML(inp.value);bindDevice(l);}return;}
      syncFieldState(inp);
      if(inp.dataset.itemQty!==undefined&&S.draft){S.draft.items[+inp.dataset.itemQty].qty=Math.max(0,+inp.value||0);}
      if(inp.dataset.itemPrice!==undefined&&S.draft){S.draft.items[+inp.dataset.itemPrice].price=Math.max(0,+inp.value||0);}
      if(inp.dataset.cartQty){S.cart[inp.dataset.cartQty]=Math.max(0,+inp.value||0);}
    });
    inp.addEventListener("change",()=>{
      syncFieldState(inp);
      if(inp.dataset.itemQty!==undefined||inp.dataset.itemPrice!==undefined||inp.dataset.cartQty) render();
    });
  });
}

/* ---------- page chrome ---------- */
const JUMPS=[["Home","dashboard"],["Vouchers","vouchers"],["Create voucher","new_voucher"],["Parties","parties"],
  ["Products","products"],["Chart of Accounts","ledger_books"],["Reports","reports"],["Cash & Bank","bank_cash"],
  ["Quick Sale","counter_sale"],["Low Stock","lowstock"],["Expenses","expenses"],["Incomes","incomes"],
  ["More / Settings","settings"],["Business Profile","business_profile"],["Bank & Tax","bank_tax"],["Financial Year","fy"],["Data Management","data_mgmt"]];
const jl=$("#jump-list");
if(jl){
  jl.innerHTML=JUMPS.map(j=>`<button type="button" data-jump="${j[1]}">${j[0]}</button>`).join("");
  jl.addEventListener("click",e=>{
    const b=e.target.closest("[data-jump]"); if(!b)return;
    S.stack=[]; S.tab="dashboard"; S.sheet=null; S.dialog=null; S.searchOpen=false;
    const name=b.dataset.jump;
    if(name==="new_voucher")S.draft=newDraft("SALE");
    if(["dashboard","vouchers","parties","settings"].includes(name))S.tab=name; else go(name);
    render();
  });
}
$$("[data-device-view]").forEach(b=>b.addEventListener("click",()=>{
  $$("[data-device-view]").forEach(x=>x.classList.remove("on")); b.classList.add("on");
  document.body.dataset.view=b.dataset.deviceView==="both"?"":b.dataset.deviceView;
}));
const dtBtn=$("#dark-toggle"); if(dtBtn)dtBtn.addEventListener("click",()=>{S.dark=!S.dark;render();});
document.addEventListener("keydown",e=>{if(e.key==="Escape"){if(S.searchOpen){S.searchOpen=false;render();}else if(S.sheet){S.sheet=null;render();}else if(S.stack.length)back();}});

/* Optional deep link: #reports, #vouchers, #parties, #products, #settings, #business_profile … */
if(location.hash.length>1){
  const h=location.hash.slice(1);
  if(["vouchers","parties","settings"].includes(h)) S.tab=h;
  else if(h==="new_voucher"){ S.draft=newDraft("SALE"); go("new_voucher"); }
  else if(SCREENS[h]) go(h);
}
render(); // starts on Home (dashboard), like the app after setup
