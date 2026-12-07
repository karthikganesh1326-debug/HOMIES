import React, { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { followUser, unfollowUser, getFollowStatus } from './services/api'


function Searchtemplate({searchdata,following , setfollowing}) {

const navigate = useNavigate()

 
  
const followuser = Number(searchdata.id);


const isfollowing =
       following.includes(followuser)
const [requested, setRequested] = useState(false)
useEffect(() => {
  if (!searchdata.privateAccount) { setRequested(false); return }
  getFollowStatus(followuser).then(status => setRequested(status === "PENDING")).catch(() => {})
}, [followuser, searchdata.privateAccount])



async function followbtn(){
  const cancelingRequest = requested && !isfollowing
  try {
    if (isfollowing || requested) await unfollowUser(followuser)
    else {
      const status = await followUser(followuser)
      if (status === "REQUESTED") { setRequested(true); return }
    }
  } catch (error) {
    console.error('Follow update failed:', error)
    return
  }

  if (isfollowing) {
    setfollowing(prev =>
      prev.filter(id => id != followuser)
    )
  } else if (!cancelingRequest) {
    setfollowing(prev => [
      ...prev,
      followuser
    ])
  }
  setRequested(false)
}


    return (

 <div className='mx-4 my-4 '>
         <div className="card-header bg-white border-0 d-flex justify-content-between align-items-center" onClick={() => navigate(`/userprofile/${searchdata.id}`)} style={{ cursor: 'pointer' }}>
        <div className="d-flex align-items-center">
          <img
            src={searchdata.profile || '/assets/default1.jpeg'}
            alt=""
            className="rounded-circle"
            width="35"      
            height="35"
          />

          <span className="ms-2 fw-semibold">{searchdata.username}</span>
        </div>

        <span className='text-info'onClick={(event)=>{ event.stopPropagation(); followbtn() }}>
          {isfollowing ? "unfollow" : requested ? "Requested" : "Follow"}</span>
         
      </div>
    </div>
    )
}

export default Searchtemplate
