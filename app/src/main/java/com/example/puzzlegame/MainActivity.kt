package com.example.puzzlegame

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {

            val tiles = remember { mutableStateListOf(1,2,3,4,5,6,7,8,0) }

            var moves by remember { mutableStateOf(0) }
            var seconds by remember { mutableStateOf(0) }
            var message by remember { mutableStateOf("") }
            var gameRunning by remember { mutableStateOf(true) }

            val prefs = getSharedPreferences("puzzle_score", Context.MODE_PRIVATE)

            var bestMoves by remember { mutableStateOf(prefs.getInt("bestMoves", Int.MAX_VALUE)) }
            var bestTime by remember { mutableStateOf(prefs.getInt("bestTime", Int.MAX_VALUE)) }

            var showWinDialog by remember { mutableStateOf(false) }

            LaunchedEffect(gameRunning){
                while(gameRunning){
                    delay(1000)
                    seconds++
                }
            }

            fun isSolvable(list: List<Int>): Boolean{

                var inv=0

                for(i in list.indices){
                    for(j in i+1 until list.size){

                        if(list[i]!=0 && list[j]!=0 && list[i]>list[j]){
                            inv++
                        }

                    }
                }

                return inv%2==0
            }

            fun generateBoard(){

                val numbers = mutableListOf(0,1,2,3,4,5,6,7,8)

                do{
                    numbers.shuffle()
                }while(!isSolvable(numbers) || numbers==listOf(1,2,3,4,5,6,7,8,0))

                tiles.clear()
                tiles.addAll(numbers)

                moves=0
                seconds=0
                message=""
                gameRunning=true
            }

            LaunchedEffect(Unit){
                generateBoard()
            }

            fun checkWin(){

                for(i in 0..7){
                    if(tiles[i]!=i+1) return
                }

                gameRunning=false
                showWinDialog=true

                if(moves<bestMoves){
                    bestMoves=moves
                    prefs.edit().putInt("bestMoves",moves).apply()
                }

                if(seconds<bestTime){
                    bestTime=seconds
                    prefs.edit().putInt("bestTime",seconds).apply()
                }

            }

            fun getHintMove():Int{

                val goal=listOf(1,2,3,4,5,6,7,8,0)

                data class Node(
                    val board:List<Int>,
                    val g:Int,
                    val h:Int,
                    val parent:Node?
                )

                fun heuristic(board:List<Int>):Int{

                    var dist=0

                    for(i in board.indices){

                        val value=board[i]

                        if(value!=0){

                            val target=value-1

                            dist+=abs(i/3-target/3)+abs(i%3-target%3)
                        }

                    }

                    return dist
                }

                val open=mutableListOf<Node>()
                val visited=mutableSetOf<List<Int>>()

                open.add(Node(tiles.toList(),0,heuristic(tiles),null))

                while(open.isNotEmpty()){

                    open.sortBy{it.g+it.h}

                    val current=open.removeAt(0)

                    if(current.board==goal){

                        var node=current

                        while(node.parent?.parent!=null){
                            node=node.parent!!
                        }

                        val start=tiles
                        val next=node.board

                        val emptyStart=start.indexOf(0)

                        return next[emptyStart]
                    }

                    visited.add(current.board)

                    val empty=current.board.indexOf(0)

                    val moves=listOf(
                        empty-3,
                        empty+3,
                        if(empty%3!=0) empty-1 else -1,
                        if(empty%3!=2) empty+1 else -1
                    )

                    for(m in moves){

                        if(m in 0..8){

                            val newBoard=current.board.toMutableList()

                            newBoard[empty]=newBoard[m]
                            newBoard[m]=0

                            if(!visited.contains(newBoard)){

                                open.add(
                                    Node(
                                        newBoard,
                                        current.g+1,
                                        heuristic(newBoard),
                                        current
                                    )
                                )
                            }

                        }

                    }

                }

                return -1
            }

            fun showHint(){

                val tile=getHintMove()

                if(tile!=-1){
                    message="💡 Move tile $tile"
                }

            }

            Column(
                modifier=Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.Center
            ){

                Text("8 Puzzle Game", color = Color.White)

                Spacer(modifier=Modifier.height(10.dp))

                Text("Moves: $moves", color = Color.White)
                Text("Time: $seconds sec", color = Color.White)

                Spacer(modifier=Modifier.height(10.dp))

                Text("Best Moves: ${if(bestMoves==Int.MAX_VALUE) "-" else bestMoves}", color = Color.White)
                Text("Best Time: ${if(bestTime==Int.MAX_VALUE) "-" else bestTime} sec", color = Color.White)

                Spacer(modifier=Modifier.height(20.dp))

                for(i in 0..2){

                    Row{

                        for(j in 0..2){

                            val index=i*3+j
                            val value=tiles[index]

                            val scale= remember{ mutableStateOf(1f) }
                            val animatedScale= animateFloatAsState(scale.value)

                            Box(
                                modifier=Modifier
                                    .size(90.dp)
                                    .padding(4.dp)
                                    .scale(animatedScale.value)
                                    .background(
                                        if(value==0) Color.Transparent else Color.White,
                                        shape=RoundedCornerShape(12.dp)
                                    )
                                    .clickable{

                                        scale.value=0.85f

                                        val emptyIndex=tiles.indexOf(0)

                                        val er=emptyIndex/3
                                        val ec=emptyIndex%3

                                        val tr=index/3
                                        val tc=index%3

                                        val validMove=
                                            (er==tr && abs(ec-tc)==1) ||
                                                    (ec==tc && abs(er-tr)==1)

                                        if(validMove && gameRunning){

                                            tiles[emptyIndex]=value
                                            tiles[index]=0

                                            moves++

                                            checkWin()
                                        }

                                        scale.value=1f

                                    },
                                contentAlignment=Alignment.Center
                            ){

                                if(value!=0){

                                    Text(
                                        text=value.toString(),
                                        color=Color.Black,
                                        style=MaterialTheme.typography.headlineMedium
                                    )
                                }

                            }

                        }

                    }

                }

                Spacer(modifier=Modifier.height(20.dp))

                Row{

                    Button(onClick={generateBoard()}){
                        Text("Shuffle")
                    }

                    Spacer(modifier=Modifier.width(10.dp))

                    Button(onClick={generateBoard()}){
                        Text("Restart")
                    }

                    Spacer(modifier=Modifier.width(10.dp))

                    Button(onClick={showHint()}){
                        Text("Hint")
                    }

                }

                Spacer(modifier=Modifier.height(20.dp))

                Text(message, color = Color.White)

            }

            if(showWinDialog){

                AlertDialog(
                    onDismissRequest={},

                    title={Text("🎉 Puzzle Solved!")},

                    text={

                        Column{

                            Text("Moves: $moves")
                            Text("Time: $seconds sec")

                            Spacer(modifier=Modifier.height(10.dp))

                            Text("Best Moves: ${if(bestMoves==Int.MAX_VALUE) "-" else bestMoves}")
                            Text("Best Time: ${if(bestTime==Int.MAX_VALUE) "-" else bestTime}")

                        }

                    },

                    confirmButton={

                        Button(
                            onClick={
                                showWinDialog=false
                                generateBoard()
                            }
                        ){
                            Text("Play Again")
                        }

                    },

                    dismissButton={

                        Button(
                            onClick={
                                finish()
                            }
                        ){
                            Text("Exit")
                        }

                    }

                )

            }

        }

    }

}