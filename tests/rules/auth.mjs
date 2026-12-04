import assert from 'node:assert/strict'
import {randomUUID} from 'node:crypto'

// Hosting Emulator supplies the Firebase CLI's local demo configuration.
const config = await (await fetch('http://127.0.0.1:5000/__/firebase/init.json')).json()
assert.equal(config.projectId,'demo-pawrescue')
const origin = 'http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:'
const email = 'demo-' + randomUUID() + '@example.test'
const password = randomUUID()
async function auth(method, body) {
  const response = await fetch(origin + method + '?key=' + encodeURIComponent(config.apiKey), {
    method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(body)
  })
  return {ok:response.ok, body:await response.json()}
}
const signup = await auth('signUp', {email,password,returnSecureToken:true})
assert.equal(signup.ok,true,'registrasi layanan Auth')
assert.ok(signup.body.idToken && signup.body.localId)
console.log('PASS Auth 1 registrasi menghasilkan UID dan token')
const login = await auth('signInWithPassword',{email,password,returnSecureToken:true})
assert.equal(login.ok,true)
assert.equal(login.body.localId,signup.body.localId)
console.log('PASS Auth 2 login ke akun yang sama')
const rejected = await auth('signInWithPassword',{email,password:randomUUID(),returnSecureToken:true})
assert.equal(rejected.ok,false)
console.log('PASS Auth 3 password yang salah ditolak')
const duplicate = await auth('signUp',{email,password,returnSecureToken:true})
assert.equal(duplicate.ok,false)
console.log('PASS Auth 4 registrasi email ganda ditolak')
const uid=login.body.localId
const documents='projects/demo-pawrescue/databases/(default)/documents'
const fields=Object.fromEntries(Object.entries({uid,name:'DEMO Penguji',email,phone:'08123456789',photoUrl:'',role:'user'}).map(([key,value])=>[key,{stringValue:value}]))
const commit=await fetch('http://127.0.0.1:8080/v1/'+documents+':commit',{
  method:'POST',headers:{'Content-Type':'application/json',Authorization:'Bearer '+login.body.idToken},
  body:JSON.stringify({writes:[{update:{name:documents+'/users/'+uid,fields},
    updateTransforms:[{fieldPath:'createdAt',setToServerValue:'REQUEST_TIME'}]}]})
})
assert.equal(commit.ok,true,await commit.text())
console.log('PASS Auth 5 token akun baru dapat membuat profil user sesuai rules')
