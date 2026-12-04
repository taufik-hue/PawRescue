// Run against a local Firestore emulator for the disposable demo-pawrescue project.
import {initializeTestEnvironment, assertSucceeds, assertFails} from '@firebase/rules-unit-testing'
import {Bytes, writeBatch, doc, setDoc, updateDoc, deleteDoc, getDoc, serverTimestamp} from 'firebase/firestore'
import {readFile} from 'node:fs/promises'

const env = await initializeTestEnvironment({projectId:'demo-pawrescue',firestore:{
  host:'127.0.0.1',port:8080,rules:await readFile(new URL('../../firestore.rules',import.meta.url),'utf8')
}})
const as = id => env.authenticatedContext(id,{email:id+'@example.test'}).firestore()
const user=as('pelapor'), other=as('tetangga'), admin=as('relawan')
const anon=env.unauthenticatedContext().firestore()
let checks=0
async function check(label,promise,allowed) {
  await (allowed ? assertSucceeds(promise) : assertFails(promise))
  console.log('PASS',++checks,label)
}
const time=serverTimestamp
const person=id=>({uid:id,name:'Penguji',phone:'08123456789',email:id+'@example.test',role:'user',photoUrl:'',createdAt:time()})
const initial=id=>({reportId:id,reporterId:'pelapor',animalName:'',animalType:'Kucing',condition:'Luka',
  description:'Luka pada kaki',address:'Kampus',latitude:-6.2,longitude:106.8,imageUrl:'reports/pelapor/'+id+'/abc-123.jpg',
  status:'Menunggu',createdAt:time(),updatedAt:time(),history:{Menunggu:{actor:'pelapor',note:'',time:time()}}})
const report=(db,id='a')=>doc(db,'reports',id)
const advance=(db,from,to,note='Diperiksa relawan')=>updateDoc(report(db),{status:to,updatedAt:time(),
  ['history.'+to]:{actor:from,note,time:time()}})
try {
  await env.clearFirestore()
  await check('registrasi role user',setDoc(doc(user,'users/pelapor'),person('pelapor')),true)
  await check('tolak role admin saat pendaftaran',setDoc(doc(other,'users/tetangga'),{...person('tetangga'),role:'admin'}),false)
  await check('tolak promosi role mandiri',updateDoc(doc(user,'users/pelapor'),{role:'admin'}),false)
  await env.withSecurityRulesDisabled(ctx=>setDoc(doc(ctx.firestore(),'users/relawan'),{...person('relawan'),role:'admin'}))
  await check('tolak pembaca anonim',getDoc(report(anon)),false)
  await check('buat laporan dan timeline awal',setDoc(report(user),initial('a')),true)
  await check('laporan dapat dibaca anggota lain',getDoc(report(other)),true)
  await check('ubah laporan sendiri saat menunggu',updateDoc(report(user),{description:'Luka kaki kiri',updatedAt:time()}),true)
  await check('tolak edit milik orang lain',updateDoc(report(other),{description:'Ubah catatan',updatedAt:time()}),false)
  await check('tolak hapus milik orang lain',deleteDoc(report(other)),false)
  await check('tolak koordinat tidak valid',setDoc(report(user,'b'),{...initial('b'),latitude:190}),false)
  await check('tolak ganti pemilik',updateDoc(report(user),{reporterId:'tetangga',updatedAt:time()}),false)
  await check('tolak status oleh pengguna',advance(user,'pelapor','Diverifikasi'),false)
  await check('tolak lompatan status',advance(admin,'relawan','Selesai'),false)
  await check('admin memverifikasi',advance(admin,'relawan','Diverifikasi'),true)
  await check('kunci setelah verifikasi',updateDoc(report(user),{description:'Coba mengubah',updatedAt:time()}),false)
  await check('tolak menghapus setelah verifikasi',deleteDoc(report(user)),false)
  await check('admin memproses',advance(admin,'relawan','Diproses'),true)
  await check('tolak pemalsuan riwayat',updateDoc(report(admin),{status:'Selesai','history.Menunggu.note':'diganti','history.Selesai':{actor:'relawan',note:'Selesai',time:time()},updatedAt:time()}),false)
  await check('tolak selesai tanpa foto',advance(admin,'relawan','Selesai'),false)
  const finish=writeBatch(admin)
  const evidence={jpeg:Bytes.fromUint8Array(new Uint8Array([255,216,255]))}
  finish.set(doc(admin,'care_photos/a'),evidence)
  finish.update(report(admin),{status:'Selesai',proofPath:'care_photos/a',updatedAt:time(),
    'history.Selesai':{actor:'relawan',note:'Sudah dirawat',time:time()}})
  await check('selesaikan dan simpan bukti bersama',finish.commit(),true)
  await check('pelapor dapat melihat bukti',getDoc(doc(user,'care_photos/a')),true)
  await check('tolak penggantian bukti',setDoc(doc(admin,'care_photos/a'),evidence),false)
  await check('buat laporan kedua',setDoc(report(user,'b'),initial('b')),true)
  await check('hapus milik sendiri saat menunggu',deleteDoc(report(user,'b')),true)
  const path='report_photos/photo'
  const jpg={jpeg:Bytes.fromUint8Array(new Uint8Array([255,216,255]))}
  const batch=writeBatch(user)
  batch.set(report(user,'photo'),{...initial('photo'),imageUrl:path})
  batch.set(doc(user,path),jpg)
  await check('simpan foto dan laporan bersama',batch.commit(),true)
  await check('anggota dapat melihat foto',getDoc(doc(other,path)),true)
  await check('tolak pembaca foto anonim',getDoc(doc(anon,path)),false)
  await check('tolak penggantian foto pengguna lain',setDoc(doc(other,path),jpg),false)
  await check('tolak foto terlalu besar',setDoc(doc(user,path),{jpeg:Bytes.fromUint8Array(new Uint8Array(204801))}),false)
  const removal=writeBatch(user)
  removal.delete(doc(user,path))
  removal.delete(report(user,'photo'))
  await check('hapus laporan dan foto bersama',removal.commit(),true)
  const pet={petId:'a',sourceReportId:'a',name:'Milo',animalType:'Kucing',imageUrl:initial('a').imageUrl,age:'1 tahun',gender:'Jantan',description:'Siap diadopsi',createdAt:time(),adoptionStatus:'available'}
  const publish=db=>{
    const b=writeBatch(db)
    b.set(doc(db,'adoption_pets/a'),pet)
    b.update(report(db),{adoptionPetId:'a'})
    return b.commit()
  }
  await setDoc(report(user,'belum'),initial('belum'))
  const tooEarly=writeBatch(admin)
  tooEarly.update(report(admin,'belum'),{adoptionPetId:'belum'})
  tooEarly.set(doc(admin,'adoption_pets/belum'),{...pet,petId:'belum',sourceReportId:'belum',imageUrl:initial('belum').imageUrl})
  await check('tolak adopsi dari laporan belum selesai',tooEarly.commit(),false)
  await check('tolak user menerbitkan adopsi',publish(user),false)
  await check('tolak katalog tanpa penandaan laporan',setDoc(doc(admin,'adoption_pets/a'),pet),false)
  await check('admin menerbitkan dari laporan selesai',publish(admin),true)
  await check('tolak pembuatan ulang demo',setDoc(doc(admin,'adoption_pets/demo_milo'),{demo:true}),false)
  const id='pelapor_a', req={requestId:id,petId:'a',userId:'pelapor',applicantName:'Penguji',phone:'08123456789',reason:'Saya bisa merawat',status:'Menunggu',createdAt:time()}
  await check('cek pengajuan sebelum transaksi',getDoc(doc(user,'adoption_requests',id)),true)
  await check('ajukan adopsi',setDoc(doc(user,'adoption_requests',id),req),true)
  await check('tolak pengajuan ganda',setDoc(doc(user,'adoption_requests',id),req),false)
  await check('jaga privasi pemohon',getDoc(doc(other,'adoption_requests',id)),false)
  await check('admin tidak dapat mengajukan adopsi',setDoc(doc(admin,'adoption_requests/relawan_a'),{...req,userId:'relawan',requestId:'relawan_a'}),false)
  await check('akun tanpa profil tidak dapat mengajukan',setDoc(doc(other,'adoption_requests/tetangga_a'),{...req,userId:'tetangga',requestId:'tetangga_a'}),false)
  await setDoc(doc(other,'users/tetangga'),person('tetangga'))
  const second='tetangga_a' 
  await check('pengajuan pemohon kedua',setDoc(doc(other,'adoption_requests',second),{...req,userId:'tetangga',requestId:second}),true)
  await check('pemohon tidak dapat menyetujui sendiri',updateDoc(doc(user,'adoption_requests',id),{status:'Disetujui'}),false)
  const approve=writeBatch(admin)
  approve.update(doc(admin,'adoption_requests',id),{status:'Disetujui'})
  approve.update(doc(admin,'adoption_pets/a'),{adoptionStatus:'adopted',approvedRequest:id})
  await check('setujui dan keluarkan dari katalog',approve.commit(),true)
  await check('tolak persetujuan kedua',updateDoc(doc(admin,'adoption_requests',second),{status:'Disetujui'}),false)
  await check('admin menolak pengajuan yang tersisa',updateDoc(doc(admin,'adoption_requests',second),{status:'Ditolak'}),true)
  console.log(checks+' pemeriksaan lulus')
} finally {await env.cleanup()}
