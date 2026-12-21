const $ = (s, root=document) => root.querySelector(s);
const $$ = (s, root=document) => [...root.querySelectorAll(s)];
let csrfToken = '';
let currentUser = null;
let toastTimer;
const pageMeta = {browse:['CAMPUS DIRECTORY','Browse items'],report:['SHARE AN UPDATE','Report an item'],matches:['SMART MATCHING','Possible matches'],claims:['OWNERSHIP','My claims'],admin:['CAMPUS OPERATIONS','Admin overview']};
const gateMessages = {report:'Sign in to report an item. An account takes a few seconds.',matches:'Sign in to see your possible matches.',claims:'Sign in to see the claims you have submitted.',admin:'Sign in as a campus administrator to use this page.'};
const statusLabel = status => ({ACTIVE:'Active',MATCHED:'Possible match',CLAIMED:'Claimed',RECOVERED:'Recovered'}[status] || status);
const esc = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
function flash(message){const el=$('#toast');el.textContent=message;el.classList.add('show');clearTimeout(toastTimer);toastTimer=setTimeout(()=>el.classList.remove('show'),2800)}
async function api(path, options={}) {
  const headers={...(options.body?{'Content-Type':'application/json'}:{}),...(options.headers||{})};
  if(options.method && !['GET','HEAD'].includes(options.method.toUpperCase())) headers['X-CSRF-TOKEN']=csrfToken;
  const response=await fetch(path,{...options,headers,credentials:'same-origin'});
  if(response.status===204)return null;
  const data=await response.json().catch(()=>({}));
  if(!response.ok)throw new Error(data.error || data.message || `Request failed (${response.status})`);
  return data;
}
async function refreshCsrf(){const result=await api('/api/auth/csrf');csrfToken=result.token}
async function refreshMatchBadge(){
  const badge=$('#match-badge');
  if(!badge)return 0;
  if(!currentUser){badge.hidden=true;badge.textContent='';return 0}
  try{
    const matches=await api('/api/matches');
    const count=matches.filter(m=>m.status==='PENDING'||m.status==='NOTIFIED').length;
    badge.textContent=count?String(count):'';
    badge.hidden=!count;
    return count;
  }catch{badge.hidden=true;badge.textContent='';return 0}
}
function showAuth(message=''){currentUser=null;$('#app-view').classList.add('hidden');$('#auth-view').classList.remove('hidden');$('#auth-message').textContent=message}
function showApp(user){currentUser=user;$('#auth-view').classList.add('hidden');$('#app-view').classList.remove('hidden');const guest=!user;$('#user-name').textContent=guest?'Guest':user.name;$('#user-role').textContent=guest?'Browse only':(user.role==='ADMIN'?'Administrator':'Student');$('#avatar').textContent=guest?'?':(user.name||'C').trim().slice(0,1).toUpperCase();$('[data-page="admin"]').classList.toggle('hidden',guest||user.role!=='ADMIN');$('#logout').firstChild.textContent=guest?'Sign in ':'Sign out ';navigate('browse');if(!guest)refreshMatchBadge()}
function showGuest(message=''){showApp(null);if(message)flash(message)}
async function submitAuth(event, kind){event.preventDefault();const form=new FormData(event.currentTarget);const payload=Object.fromEntries(form.entries());$('#auth-message').textContent='';try{const user=await api(`/api/auth/${kind}`,{method:'POST',body:JSON.stringify(payload)});await refreshCsrf();showApp(user)}catch(error){$('#auth-message').textContent=error.message}}
$$('[data-auth-tab]').forEach(button=>button.addEventListener('click',()=>{$$('[data-auth-tab]').forEach(b=>b.classList.toggle('active',b===button));$('#login-form').classList.toggle('hidden',button.dataset.authTab!=='login');$('#register-form').classList.toggle('hidden',button.dataset.authTab!=='register');$('#auth-message').textContent=''}));
$('#login-form').addEventListener('submit',e=>submitAuth(e,'login'));$('#register-form').addEventListener('submit',e=>submitAuth(e,'register'));
$('#logout').addEventListener('click',async()=>{if(!currentUser){showAuth();return}try{await api('/api/auth/logout',{method:'POST'})}catch{} await refreshCsrf();showGuest('You have signed out.')});
$('#browse-as-guest').addEventListener('click',()=>showGuest());
$('#main-nav').addEventListener('click',e=>{const button=e.target.closest('[data-page]');if(button)navigate(button.dataset.page)});
function navigate(page){if(!currentUser&&gateMessages[page]){showAuth(gateMessages[page]);return}if(page==='admin'&&currentUser?.role!=='ADMIN')page='browse';$$('.nav-link').forEach(b=>b.classList.toggle('active',b.dataset.page===page));$('#page-kicker').textContent=pageMeta[page][0];$('#page-title').textContent=pageMeta[page][1];({browse:renderBrowse,report:renderReport,matches:renderMatches,claims:renderClaims,admin:renderAdmin}[page])()}
function empty(message){return `<div class="empty">${esc(message)}</div>`}
async function renderBrowse(){const host=$('#page-content');host.innerHTML=`<div class="welcome-row"><div><h2>Find what you’re looking for</h2><p>Browse active campus reports and possible finds.</p></div><button class="button primary" data-go-report>＋ Report an item</button></div><div id="match-banner"></div><div class="stat-grid${currentUser?'':' guest'}"><div class="stat-card"><small>LOST REPORTS</small><strong id="lost-count">—</strong></div><div class="stat-card"><small>FOUND ITEMS</small><strong id="found-count">—</strong></div>${currentUser?'<div class="stat-card"><small>YOUR REPORTS</small><strong id="mine-count">—</strong></div>':''}</div><section class="panel"><div class="toolbar"><input id="search-keyword" placeholder="Search name or description"><select id="search-type"><option value="">All reports</option><option value="LOST">Lost</option><option value="FOUND">Found</option></select><select id="search-location"><option value="">All campus locations</option></select><button id="search-button">Search</button></div><div id="item-results" class="item-grid"></div></section>`;
$('[data-go-report]').onclick=()=>navigate('report');const locs=await api('/api/locations');$('#search-location').innerHTML+=locs.map(l=>`<option value="${l.locationId}">${esc(l.fullLocation||l.locationName)}</option>`).join('');$('#search-button').onclick=loadItems;$('#search-keyword').addEventListener('keydown',e=>{if(e.key==='Enter')loadItems()});if(currentUser){try{const mine=await api('/api/items?mine=true');$('#mine-count').textContent=mine.length}catch{$('#mine-count').textContent='—'}}await loadItems();
const matchCount=await refreshMatchBadge();const banner=$('#match-banner');
if(banner&&matchCount>0){banner.innerHTML=`<div class="match-banner"><strong>${matchCount} possible match${matchCount===1?'':'es'}</strong> found for your reports.<button class="link-inline" data-goto-matches>See them <span>→</span></button></div>`;$('[data-goto-matches]').onclick=()=>navigate('matches')}}
async function loadItems(){const params=new URLSearchParams();const keyword=$('#search-keyword')?.value.trim(),type=$('#search-type')?.value,locationId=$('#search-location')?.value;if(keyword)params.set('keyword',keyword);if(type)params.set('type',type);if(locationId)params.set('locationId',locationId);const host=$('#item-results');if(!host)return;host.innerHTML=empty('Loading campus listings…');try{const items=await api(`/api/items?${params}`);$('#lost-count').textContent=items.filter(i=>i.itemType==='LOST').length;$('#found-count').textContent=items.filter(i=>i.itemType==='FOUND').length;host.innerHTML=items.length?items.map(itemCard).join(''):empty('No reports match your search yet.');$$('[data-claim]').forEach(b=>b.onclick=()=>submitClaim(Number(b.dataset.claim)));$$('[data-signin]').forEach(b=>b.onclick=()=>showAuth(gateMessages.report))}catch(error){host.innerHTML=`<div class="error-banner">${esc(error.message)}</div>`}}
function itemCard(item){const own=item.mine;return `<article class="item-card"><div class="item-card-top"><span class="tag ${item.itemType==='FOUND'?'found':''}">${esc(item.itemType)}</span>${item.status==='MATCHED'?'<span class="tag match">Possible match</span>':''}<span class="tag status">#${item.itemId}</span></div><h3>${esc(item.name)}</h3><div class="category">${esc(item.category)} · ${esc(item.location)}</div><p>${esc(item.description||'No extra details shared.')}</p><div class="item-meta"><span>${esc(item.itemDate)}</span><span>${own?'Your report':esc(statusLabel(item.status))}</span></div>${item.itemType==='FOUND'&&!own?`<button class="button secondary" ${currentUser?`data-claim="${item.itemId}"`:'data-signin'}>This might be mine <span>→</span></button>`:''}</article>`}
async function submitClaim(itemId){const verificationDetails=prompt('Describe a detail that proves this item belongs to you.');if(!verificationDetails)return;try{await api('/api/claims',{method:'POST',body:JSON.stringify({itemId,verificationDetails})});flash('Claim submitted for review.')}catch(error){flash(error.message)}}
async function renderReport(){
  const host=$('#page-content');
  host.innerHTML=`<div class="welcome-row"><div><h2>Tell the campus what happened</h2><p>Include a few useful details so the right person can recognize the item.</p></div></div><section class="panel"><form id="report-form"><div class="field-grid"><div class="field"><label>Report type<select name="itemType" required><option value="LOST">I lost an item</option><option value="FOUND">I found an item</option></select></label></div><div class="field"><label>Item date<input type="date" name="itemDate" required></label></div><div class="field"><label>Item name<input name="name" required maxlength="150" placeholder="e.g. Blue water bottle"></label></div><div class="field"><label>Category<select name="category" id="report-category" required><option value="">Choose a category</option></select></label><small>Picking from the list is what lets two reports match.</small></div><div class="field"><label>Campus location<select name="locationId" id="report-location" required><option value="">Choose a location</option></select></label></div><div class="field full"><label>Description<textarea name="description" maxlength="2000" placeholder="Color, brand, identifying details, or where it was last seen"></textarea></label><small>Don’t include private contact details.</small></div></div><div class="form-actions"><button class="button primary">Submit report <span>→</span></button></div></form></section>`;
  // Both lists come from the server: locations, and the categories a report may use.
  // The API refuses a category that is not on its list, so the form cannot drift from it.
  const [locs,cats]=await Promise.all([api('/api/locations'),api('/api/categories')]);
  $('#report-location').innerHTML+=locs.map(l=>`<option value="${l.locationId}">${esc(l.fullLocation||l.locationName)}</option>`).join('');
  $('#report-category').innerHTML+=cats.map(c=>`<option value="${esc(c)}">${esc(c)}</option>`).join('');
  $('#report-form').elements.itemDate.value=new Date().toISOString().slice(0,10);
  $('#report-form').onsubmit=async e=>{
    e.preventDefault();
    const data=Object.fromEntries(new FormData(e.currentTarget).entries());
    data.locationId=Number(data.locationId);
    try{
      await api('/api/items',{method:'POST',body:JSON.stringify(data)});
      flash('Your report is live. Matching has started.');
      await refreshMatchBadge();
      navigate('matches')
    }catch(error){flash(error.message)}
  }
}
async function renderMatches(){
  const host=$('#page-content');
  host.innerHTML=`<div class="welcome-row"><div><h2>Potential connections</h2><p>Ranked by the same matching algorithm used by the desktop app.</p></div></div>
    <section class="panel"><div class="panel-head"><div><h3>Possible matches</h3><p>70 and above. These are saved, and the found item can be claimed.</p></div></div><div id="matches-table"></div></section>
    <section class="panel"><div class="panel-head"><div><h3>Low confidence suggestions</h3><p>50 to 69. Worth a look, not saved, and not claimable.</p></div></div><div id="suggestions-table"></div></section>`;
  const target=$('#matches-table');
  try{
    const matches=await api('/api/matches');
    target.innerHTML=matches.length
      ?`<div class="table-wrap"><table><thead><tr><th>SCORE</th><th>LOST REPORT</th><th>FOUND ITEM</th><th>STATUS</th><th>WHY</th><th></th></tr></thead><tbody>${matches.map(m=>`<tr><td class="match-score">${Number(m.score).toFixed(1)}%</td><td><strong>${esc(m.lostItem?.name||'Item')}</strong><br>${esc(m.lostItem?.category||'')} · ${esc(m.lostItem?.location||'')}</td><td><strong>${esc(m.foundItem?.name||'Item')}</strong><br>${esc(m.foundItem?.category||'')} · ${esc(m.foundItem?.location||'')}</td><td>${esc(m.status)}</td><td class="why">${m.breakdown?esc(m.breakdown):'<span class="muted-note">Saved under the earlier weights, so only the score is stored.</span>'}</td><td>${m.foundItem&&!m.foundItem.mine?`<button class="button secondary" data-claim="${m.foundItem.itemId}">Claim</button>`:''}</td></tr>`).join('')}</tbody></table></div>`
      :empty('No confirmed matches yet. New reports are compared automatically.');
    $$('[data-claim]').forEach(b=>b.onclick=()=>submitClaim(Number(b.dataset.claim)));
  }catch(error){target.innerHTML=`<div class="error-banner">${esc(error.message)}</div>`}
  try{
    const list=await api('/api/matches/suggestions');
    // The student may have clicked to another page while this was loading.
    const suggestions=$('#suggestions-table');
    if(!suggestions) return;
    suggestions.innerHTML=list.length
      ?`<div class="table-wrap"><table><thead><tr><th>SCORE</th><th>LOST REPORT</th><th>FOUND ITEM</th><th>WHY</th></tr></thead><tbody>${list.map(s=>`<tr class="suggestion"><td><span class="tag low">${Number(s.score).toFixed(1)}%</span></td><td><strong>${esc(s.lostItem?.name||'Item')}</strong><br>${esc(s.lostItem?.category||'')} · ${esc(s.lostItem?.location||'')}</td><td><strong>${esc(s.foundItem?.name||'Item')}</strong><br>${esc(s.foundItem?.category||'')} · ${esc(s.foundItem?.location||'')}</td><td class="why">${esc(s.breakdown||'')}${s.keywords&&s.keywords.length?`<div class="keywords">Key words in both: ${esc(s.keywords.join(', '))}</div>`:''}</td></tr>`).join('')}</tbody></table></div>`
      :empty('Nothing close yet. A suggestion appears when a pair scores 50 to 69.');
  }catch(error){suggestions.innerHTML=`<div class="error-banner">${esc(error.message)}</div>`}
}
async function renderClaims(){const host=$('#page-content');host.innerHTML=`<div class="welcome-row"><div><h2>Your ownership requests</h2><p>Claims are reviewed by a campus administrator.</p></div></div><section class="panel"><div id="claims-table"></div></section>`;const target=$('#claims-table');try{const claims=await api('/api/claims/mine');target.innerHTML=claims.length?`<div class="table-wrap"><table><thead><tr><th>CLAIM</th><th>ITEM</th><th>VERIFICATION DETAILS</th><th>SUBMITTED</th><th>STATUS</th></tr></thead><tbody>${claims.map(c=>`<tr><td>#${c.claimId}</td><td>#${c.itemId}</td><td>${esc(c.verificationDetails)}</td><td>${esc((c.claimDate||'').replace('T',' ').slice(0,16))}</td><td><span class="tag status">${esc(c.status)}</span></td></tr>`).join('')}</tbody></table></div>`:empty('You have not submitted any claims.') }catch(error){target.innerHTML=`<div class="error-banner">${esc(error.message)}</div>`}}
async function renderAdmin(){const host=$('#page-content');host.innerHTML=`<div class="welcome-row"><div><h2>Campus overview</h2><p>Review claims and watch recovery activity.</p></div></div><div id="admin-stats" class="admin-grid"></div><section class="panel"><div class="panel-head"><div><h3>Pending ownership claims</h3><p>Approvals resolve related item and match states atomically.</p></div></div><div id="pending-table"></div></section><section class="panel"><div class="panel-head"><div><h3>Item inventory</h3><p>Every report on the site, whatever its status.</p></div><select id="admin-status-filter"><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="MATCHED">Possible match</option><option value="CLAIMED">Claimed</option><option value="RECOVERED">Recovered</option></select></div><div id="admin-items-table"></div></section><section class="panel"><div class="panel-head"><div><h3>All claims</h3><p>Every claim ever filed, newest first.</p></div></div><div id="admin-claims-table"></div></section>`;try{const data=await api('/api/admin/analytics');$('#admin-stats').innerHTML=[['LOST ITEMS',data.totalLostItems],['FOUND ITEMS',data.totalFoundItems],['ACTIVE REPORTS',data.activeReports],['RECOVERED',data.recoveredItems],['PENDING CLAIMS',data.pendingClaims],['APPROVED CLAIMS',data.approvedClaims],['REJECTED CLAIMS',data.rejectedClaims],['RECOVERY RATE',`${Number(data.recoveryRatePercentage||0).toFixed(1)}%`]].map(([label,value])=>`<div class="stat-card"><small>${label}</small><strong>${esc(value??0)}</strong></div>`).join('');const claims=await api('/api/claims/admin/pending');$('#pending-table').innerHTML=claims.length?`<div class="table-wrap"><table><thead><tr><th>CLAIM</th><th>ITEM</th><th>CLAIMANT</th><th>PROOF</th><th>ACTION</th></tr></thead><tbody>${claims.map(c=>`<tr><td>#${c.claimId}</td><td>#${c.itemId}</td><td>User #${c.userId}</td><td>${esc(c.verificationDetails)}</td><td><div class="row-actions"><button class="button secondary" data-approve="${c.claimId}">Approve</button><button class="button danger" data-reject="${c.claimId}">Reject</button></div></td></tr>`).join('')}</tbody></table></div>`:empty('There are no pending claims.');$$('[data-approve]').forEach(b=>b.onclick=()=>reviewClaim(b.dataset.approve,'approve'));$$('[data-reject]').forEach(b=>b.onclick=()=>reviewClaim(b.dataset.reject,'reject'));$('#admin-status-filter').onchange=e=>renderAdminItems(e.target.value);await renderAdminItems('ALL');await renderAdminClaims()}catch(error){host.innerHTML=`<div class="error-banner">${esc(error.message)}</div>`}}
async function renderAdminItems(status){
  const target=$('#admin-items-table');if(!target)return;
  target.innerHTML=empty('Loading items…');
  try{
    const items=await api(`/api/items?status=${encodeURIComponent(status)}`);
    target.innerHTML=items.length
      ?`<div class="table-wrap"><table><thead><tr><th>#</th><th>ITEM</th><th>TYPE</th><th>CATEGORY</th><th>STATUS</th><th>DATE</th><th>OWNER</th></tr></thead><tbody>${items.map(i=>`<tr><td>#${i.itemId}</td><td><strong>${esc(i.name)}</strong></td><td>${esc(i.itemType)}</td><td>${esc(i.category)}</td><td><span class="tag status">${esc(statusLabel(i.status))}</span></td><td>${esc(i.itemDate)}</td><td>${esc(i.ownerName||'—')}</td></tr>`).join('')}</tbody></table></div>`
      :empty('No reports with that status.');
  }catch(error){target.innerHTML=`<div class="error-banner">${esc(error.message)}</div>`}
}
async function renderAdminClaims(){
  const target=$('#admin-claims-table');if(!target)return;
  target.innerHTML=empty('Loading claims…');
  try{
    const claims=await api('/api/claims/admin/all');
    target.innerHTML=claims.length
      ?`<div class="table-wrap"><table><thead><tr><th>CLAIM</th><th>ITEM</th><th>CLAIMANT</th><th>STATUS</th><th>FILED</th><th>PROOF</th></tr></thead><tbody>${claims.map(c=>`<tr><td>#${c.claimId}</td><td>#${c.itemId}</td><td>User #${c.userId}</td><td><span class="tag status">${esc(c.status)}</span></td><td>${esc((c.claimDate||'').replace('T',' ').slice(0,16))}</td><td>${esc(c.verificationDetails)}</td></tr>`).join('')}</tbody></table></div>`
      :empty('No claims have been filed yet.');
  }catch(error){target.innerHTML=`<div class="error-banner">${esc(error.message)}</div>`}
}
async function reviewClaim(id,action){if(!confirm(`${action==='approve'?'Approve':'Reject'} claim #${id}?`))return;try{await api(`/api/claims/${id}/${action}`,{method:'POST'});flash(action==='approve'?'Claim approved.':'Claim rejected.');renderAdmin()}catch(error){flash(error.message)}}
(async()=>{try{await refreshCsrf()}catch{}try{const user=await api('/api/auth/me');showApp(user)}catch{showGuest()}})();
