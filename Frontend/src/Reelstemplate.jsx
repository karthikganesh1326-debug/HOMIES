import React, { useEffect,useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { recordReelView, toggleReelLike, deleteReel, submitReport } from './services/api'



function Reelstemplate({ reeldata, currentUserId, onDelete }) {

let reelref = useRef(null)

const [likebtn , setlikebtn] = useState(reeldata.liked)

const [like , setlike] = useState(reeldata)
const viewedRef = useRef(false)
const [menuOpen, setMenuOpen] = useState(false)
const [deleteError, setDeleteError] = useState("")
const isOwner = Number(currentUserId) === Number(reeldata.user.id)


const navigate = useNavigate()


function userdetail(id){
  navigate(`/userprofile/${reeldata.user.id}`)
}

useEffect(()=>{

  const observer = new IntersectionObserver(
    ([entry])=>{
      if(entry.isIntersecting){
        reelref.current.play()
        if (!viewedRef.current) {
          viewedRef.current = true
          recordReelView(reeldata.id).then(setlike).catch(console.error)
        }
      }
      else{
        reelref.current.pause()
      }
    },{
    threshold : 0.7
    }
  )
  observer.observe(reelref.current)

  return(
    ()=>observer.disconnect()
  
  )

},[reeldata.id])


async function likebutton(){
  try {
    const updated = await toggleReelLike(reeldata.id)
    setlike(updated)
    setlikebtn(updated.liked)
  } catch (error) {
    console.error('Reel like update failed:', error)
  }
}

async function removeOwnReel() {
  if (!window.confirm("Delete this reel?")) return
  setDeleteError("")
  try {
    await deleteReel(reeldata.id)
    onDelete?.(reeldata.id)
  } catch (error) {
    setDeleteError(error.message || "Could not delete this reel.")
  }
}

async function reportReel() {
  const reason = window.prompt("Report reason: SPAM, HARASSMENT, INAPPROPRIATE_CONTENT, IMPERSONATION, FAKE_ACCOUNT, OTHER", "SPAM")
  if (!reason) return
  try { await submitReport("REEL", reeldata.id, reason.trim().toUpperCase()); setMenuOpen(false); window.alert("Report submitted for review.") }
  catch (error) { setDeleteError(error.message || "Could not submit report.") }
}




  return (
    <div className="d-flex justify-content-center mb-4 reel-item ">

      <div
        className="position-relative bg-dark rounded-4 overflow-hidden reel-video-card"
        style={{
          width: "400px",
          height: "590px"
        }}
      >

        <div className="position-absolute top-0 end-0 p-3" style={{ zIndex: 2 }}>
          <i className="bi bi-three-dots fs-5 text-white" role="button" onClick={() => setMenuOpen(value => !value)}></i>
          {menuOpen && <div className="position-absolute end-0 bg-white border rounded-3 shadow" style={{ width: "150px", zIndex: 3 }}>
            {isOwner ? <div className="p-3 text-danger" role="button" onClick={removeOwnReel}><i className="bi bi-trash me-2"></i>Delete reel</div>
              : <div className="p-3" role="button" onClick={reportReel}><i className="bi bi-flag me-2"></i>Report reel</div>}
            <div className="p-3 border-top" role="button" onClick={() => setMenuOpen(false)}>Cancel</div>
          </div>}
        </div>
        {deleteError && <div className="position-absolute top-0 start-0 p-3 text-white bg-danger" style={{ zIndex: 3 }}>{deleteError}</div>}

        {/* Video */}
        <video
          ref={reelref}
          src={reeldata.video}
          controls
          className="w-100 h-100 reel-feed-video"
          style={{ objectFit: "cover" }}
          autoPlay
          muted
          loop
        />


        {/* User */}
        <div onClick={()=>userdetail(reeldata.user.id)} className="position-absolute top-0 start-0 p-3 d-flex align-items-center">

          <img
            src={reeldata.user.profile || '/assets/default1.jpeg'}
            alt=""
            className="rounded-circle border border-white"
            width="40"
            height="40"
          />

          <span className="ms-2 fw-semibold text-white">
            {reeldata.user.username}
          </span>

        </div>


        {/* Caption */}
        <div className="position-absolute bottom-0 start-0 p-3 text-white">

          <strong>{reeldata.user.username}</strong>

          <span className="ms-2">
            {reeldata.caption}
          </span>

        </div>


        {/* Actions */}
        <div className="position-absolute bottom-0 end-0 p-3 d-flex flex-column gap-4 text-white">


           {/* like */}
          <div className="text-center">
            <div>
              <i   className=
              {likebtn ? "bi bi-heart-fill text-danger fs-4 me-3" :"bi bi-heart fs-4 me-3"} 
                  onClick={likebutton}>

            </i>
            </div>
            
            <small>{like.likes}</small>
          </div>

          <div className="text-center">
            <div>💬</div>
            <small>{reeldata.comments}</small>
          </div>

          <div className="text-center">
            <div>👁️</div>
            <small>{like.views}</small>
          </div>

        </div>

      </div>

    </div>
  )
}

export default Reelstemplate
