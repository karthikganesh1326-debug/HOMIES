import React, { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { followUser, unfollowUser, getFollowStatus } from './services/api'

function Suggestitemplate({suggest, following , setfollowing}) {



const navigate = useNavigate()

const followuser = Number(suggest.id);


const isfollowing =
       following.includes(followuser)
const [requested, setRequested] = useState(false)
useEffect(() => {
  if (!suggest.privateAccount) { setRequested(false); return }
  getFollowStatus(followuser).then(status => setRequested(status === "PENDING")).catch(() => {})
}, [followuser, suggest.privateAccount])



async function followbtn(){
  try {
    if (isfollowing || requested) {
      await unfollowUser(followuser)
      setfollowing(prev => prev.filter(id => Number(id) !== followuser))
    } else {
      const status = await followUser(followuser)
      if (status === "REQUESTED") { setRequested(true); return }
      setfollowing(prev => [...prev, followuser])
    }
    setRequested(false)
  } catch (error) {
    console.error('Follow update failed:', error)
  }

}

function userdetail(id){
  navigate(`/userprofile/${id}`)
}

  return (
     <div className='mx-4 my-4 '>
         <div className="card-header bg-white border-0 d-flex justify-content-between align-items-center">
        <div className="d-flex align-items-center" onClick={()=>userdetail(suggest.id)}>
          <img
            src={suggest.profile || '/assets/default1.jpeg'}
            alt=""
            className="rounded-circle"
            width="35"      
            height="35"
          />

          <span className="ms-2 fw-semibold">{suggest.username}</span>
        </div>

        <span className='text-info'onClick={()=>followbtn()}
           style={{ cursor: "pointer" }}>
          {isfollowing ? "unfollow" : requested ? "Requested" : "Follow"}</span>
         
      </div>
    </div>
  )
}

export default Suggestitemplate
