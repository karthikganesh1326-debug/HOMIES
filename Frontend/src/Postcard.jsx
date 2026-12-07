import React, { useEffect, useState,useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import { followUser, unfollowUser, togglePostLike, togglePostSave, deletePost, submitReport } from "./services/api"


function Postcard({ post,deletepost ,following , setfollowing, currentUserId}) {


  const [likebtn , setlikebtn] = useState(post.liked)
   const [like , setlike] = useState(post)

    const [threedot , setthreedot] = useState(false)
    

      const [bookmark , setbookmark] = useState(Boolean(post.saved))
    const [deleteError, setDeleteError] = useState("")
    const isOwner = Number(currentUserId) === Number(post.user.id)
    const followuser = Number(post.user.id)

let threedotref = useRef(null)

 let navigate = useNavigate()

useEffect(
  ()=>{
      function handle(event){
          if(threedotref.current && !threedotref.current.contains(event.target)){
            setthreedot(false)
          }

      }
 

  document.addEventListener("click" , handle)

  return( ()=>document.removeEventListener("click" , handle) )
  
},[])




async function likebutton(){
  try {
    const updated = await togglePostLike(post.id)
    setlike(updated)
    setlikebtn(updated.liked)
  } catch (error) {
    console.error('Like update failed:', error)
  }
}

const isfollowing =
       following.includes(followuser)


function threedotsbtn(){
  setthreedot((prev)=>!prev)
}

async function followbtn(){
  try {
    if (isfollowing) await unfollowUser(followuser)
    else await followUser(followuser)
  } catch (error) {
    console.error('Follow update failed:', error)
    return
  }

  if (isfollowing) {
    setfollowing(prev =>
      prev.filter(id => id != followuser)
    )
  } else {
    setfollowing(prev => [
      ...prev,
      followuser
    ])
  }
}

function remove(id){
  deletepost(id)
}

async function removeOwnPost() {
  if (!window.confirm("Delete this post?")) return
  setDeleteError("")
  try {
    await deletePost(post.id)
    deletepost(post.id)
  } catch (error) {
    setDeleteError(error.message || "Could not delete this post.")
  }
}

async function reportPost() {
  const reason = window.prompt("Report reason: SPAM, HARASSMENT, INAPPROPRIATE_CONTENT, IMPERSONATION, FAKE_ACCOUNT, OTHER", "SPAM")
  if (!reason) return
  try { await submitReport("POST", post.id, reason.trim().toUpperCase()); setthreedot(false); window.alert("Report submitted for review.") }
  catch (error) { setDeleteError(error.message || "Could not submit report.") }
}

function userdetails(id){
  navigate(`/userprofile/${post.user.id}`)
}

async function bookbtn(){
  try {
    const updated = await togglePostSave(post.id)
    setlike(updated)
    setbookmark(updated.saved)
  } catch (error) {
    console.error('Save update failed:', error)
  }
}

  return (
    
    <div className="card border-1 rounded-2 mx-auto mb-4 home-post-card" style={{ maxWidth: "470px"  }}>
      {/* Header */}
      <div  className="card-header bg-white border-0 d-flex justify-content-between align-items-center">
        <div  onClick={()=>userdetails(post.user.id)} className="d-flex align-items-center">
          <img
            src={post.user.profile || "/assets/default1.jpeg"}
            alt=""
            className="rounded-circle"
            width="35"
            height="35"
          />

          <span className="ms-2 fw-semibold">{post.user.username}</span>
        </div>

       <div className="position-relative" ref={threedotref}>

    {/* Three dots */}
    <i
      className="bi bi-three-dots fs-5"
      onClick={threedotsbtn}
      style={{ cursor: "pointer" }}
    ></i>


    {/* Menu */}
    {threedot && (
      <div
        className="position-absolute bg-white border rounded-3 shadow"
        style={{
          top: "25px",
          right: "0",
          width: "170px",
          zIndex: 1000
        }}
      >

        {isOwner ? (
          <div className="p-3 text-danger" onClick={removeOwnPost} style={{ cursor: "pointer" }}>
            <i className="bi bi-trash me-2"></i>Delete post
          </div>
        ) : <>
        {/* Follow */}
        <div
          className="p-3"
          onClick={followbtn}
          style={{ cursor: "pointer" }}
        >
          <i className="bi bi-person-plus me-2"></i>

          {isfollowing ? "Unfollow" : "Follow"}
        </div>
        <div className="p-3" onClick={reportPost} style={{ cursor: "pointer" }}>
          <i className="bi bi-flag me-2"></i>Report post
        </div>
        </>}


        {/* Not interested */}
        <div
          className="p-3"
           onClick={()=>remove(post.id)}
          style={{ cursor: "pointer" }}
        >
          <i className="bi bi-eye-slash me-2"></i>

          Not interested
        </div>

      </div>
    )}

  </div>


      </div>

      {deleteError && <div className="text-danger small px-3 pb-2">{deleteError}</div>}

      {/* Post Image */}
      <img
        src={post.image}
        alt=""
        className="card-img-top"
        style={{ width: "100%", height: "auto", display: "block" }}
      />

      {/* Action Icons */}
      <div className="card-body">

        <div className="d-flex justify-content-between mb-2">

          <div>
            <i   className={likebtn ? "bi bi-heart-fill text-danger fs-4 me-3" :"bi bi-heart fs-4 me-3" } 
                  
                  onClick={likebutton}>

            </i>
            <i className="bi bi-chat fs-4 me-3"  onClick={()=>navigate('/messages')}></i>
            <i   onClick={()=>navigate('/messages')} className="bi bi-send fs-4"></i>
          </div>

          <i className={bookmark? "bi bi-bookmark-fill   text-info fs-4" :"bi bi-bookmark fs-4"}
          onClick={bookbtn}
          style={{ transform: "translateY(-11px)" }}
          ></i>

        </div>

        {/* Likes */}
        <p className="fw-semibold mb-1">{like.likes} likes</p>

        {/* Caption */}
        <p className="mb-1">
          <span className="fw-semibold me-2">
            {post.user.username}
          </span>

          {post.caption}
        </p>

        {/* Comments */}
        <small className="text-secondary"  onClick={()=>navigate('/messages')}>
          View all {post.comments} comments
        </small>

      </div>
    </div>
  );
}

export default Postcard;
   

