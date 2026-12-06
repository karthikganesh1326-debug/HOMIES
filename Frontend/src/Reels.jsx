import React, { useState,useEffect } from 'react'
import Reelstemplate from './Reelstemplate'
import { getReels, getCurrentUser } from './services/api'

function Reels() {

const [reels , setreels] = useState([])
const [currentUserId, setCurrentUserId] = useState(null)


  useEffect(()=>{
  
      Promise.all([getReels(), getCurrentUser()]).then(([data, user]) => {
        setreels(data)
        setCurrentUserId(user.id)
      })
      .catch((err)=>{
        console.log(err)
      })
  
    },[])


    const reelsdata =  reels.map((reels)=>(
        <Reelstemplate
        
            key={reels.id}
            reeldata = {reels}
            currentUserId={currentUserId}
            onDelete={id => setreels(current => current.filter(item => item.id !== id))}
        
        />
    ))


  return (
    <div className="reels-container">
        {reelsdata}
    </div>
  )
}

export default Reels
