import {initializeTestEnvironment, assertSucceeds, assertFails} from '@firebase/rules-unit-testing'
import {ref, uploadBytes, deleteObject, getMetadata} from 'firebase/storage'
import {doc,setDoc,deleteDoc} from 'firebase/firestore'
import {readFile} from 'node:fs/promises'

const env=await initializeTestEnvironment({projectId:'demo-pawrescue',
  firestore:{host:'127.0.0.1',port:8080},
  storage:{host:'127.0.0.1',port:9199,rules:await readFile(new URL('../../storage.rules',import.meta.url),'utf8')}})
const bucket='gs://demo-pawrescue.appspot.com'
const user=env.authenticatedContext('pelapor').storage(bucket)
const other=env.authenticatedContext('tetangga').storage(bucket)
const anon=env.unauthenticatedContext().storage(bucket)
const file='reports/pelapor/photo-test/abc-111.jpg'
let count=0
async function check(title,promise,ok) {
  await (ok?assertSucceeds(promise):assertFails(promise))
  console.log('PASS',++count,title)
}
const upload=(client,path,type='image/jpeg')=>uploadBytes(ref(client,path),new Uint8Array([255,216,255,217]),{contentType:type})
try {
  await check('unggah ke folder sendiri',upload(user,file),true)
  await check('anggota dapat mengakses metadata foto',getMetadata(ref(other,file)),true)
  await check('tolak baca anonim',getMetadata(ref(anon,file)),false)
  await check('tolak timpa foto yang ada',upload(user,file),false)
  await check('tolak unggah ke folder orang lain',upload(other,'reports/pelapor/photo-test/abc-222.jpg'),false)
  await check('tolak tipe konten salah',upload(user,'reports/pelapor/photo-test/abc-333.jpg','text/plain'),false)
  await env.withSecurityRulesDisabled(c=>setDoc(doc(c.firestore(),'reports/photo-test'),{imageUrl:file}))
  await check('lindungi foto yang sedang dirujuk',deleteObject(ref(user,file)),false)
  await env.withSecurityRulesDisabled(c=>deleteDoc(doc(c.firestore(),'reports/photo-test')))
  await check('bersihkan foto setelah laporan dihapus',deleteObject(ref(user,file)),true)
  console.log(count+' pemeriksaan Storage lulus')
} finally {await env.cleanup()}
